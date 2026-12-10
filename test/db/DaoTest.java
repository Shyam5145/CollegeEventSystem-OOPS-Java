package db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import models.Administrator;
import models.Club;
import models.ClubCoordinator;
import models.ClubStatus;
import models.Event;
import models.EventCategory;
import models.Registration;
import models.RegistrationStatus;
import models.Student;
import models.User;
import utilities.Pair;

/** Unit tests of the JDBC layer: each DAO's CRUD, plus the table rules (keys, cascades). */
@DisplayName("DAO classes: JDBC CRUD on a fresh SQLite database")
class DaoTest {
    @TempDir
    Path folder;

    private Connection c;
    private final UserDAO users = new UserDAO();
    private final ClubDAO clubs = new ClubDAO();
    private final EventDAO events = new EventDAO();
    private final RegistrationDAO registrations = new RegistrationDAO();

    @BeforeEach
    void setUp() throws Exception {
        DatabaseManager.init(folder.toString());          // empty database with all tables
        c = DatabaseManager.getConnection();
        users.insert(c, new Administrator("A001", "Admin", "admin@college.edu", "h"));
        users.insert(c, new ClubCoordinator("C001", "Ravi Kumar", "ravi@college.edu", "h"));
        users.insert(c, new Student("S001", "Asha Rao", "asha@college.edu", "h", 2, 'A'));
        clubs.insert(c, new Club("K001", "Coding Club", "Contests", "C001", ClubStatus.APPROVED));
        events.insert(c, new Event("E001", "Code Sprint", "K001", EventCategory.TECHNICAL,
                LocalDate.of(2027, 1, 15), "Lab 3", 30, 50.0));
    }

    @AfterEach
    void tearDown() {
        DatabaseManager.closeConnection();
    }

    @Test
    @DisplayName("tables are created and the connection is reused")
    void connection() throws Exception {
        assertTrue(c == DatabaseManager.getConnection());
        assertEquals(3, users.count(c));
    }

    @Test
    @DisplayName("Create + Read: INSERT then SELECT gives back the same user")
    void insertAndFind() throws Exception {
        List<User> all = users.findAll(c);
        assertEquals(java.util.Arrays.asList("A001", "C001", "S001"), all.stream().map(User::getId).collect(java.util.stream.Collectors.toList()));
        Student s = (Student) all.get(2);
        assertEquals("Asha Rao", s.getName());
        assertEquals(2, s.getYear());
        assertEquals('A', s.getSection());
    }

    @Test
    @DisplayName("Update: UPDATE changes the stored row")
    void update() throws Exception {
        Club club = clubs.findAll(c).get(0);
        club.setName("Coding & AI Club");
        club.setStatus(ClubStatus.REJECTED);
        clubs.update(c, club);
        Club reloaded = clubs.findAll(c).get(0);
        assertEquals("Coding & AI Club", reloaded.getName());
        assertEquals(ClubStatus.REJECTED, reloaded.getStatus());
    }

    @Test
    @DisplayName("Delete: DELETE removes the row")
    void delete() throws Exception {
        registrations.insert(c, new Registration("S001", "E001", RegistrationStatus.REGISTERED));
        registrations.delete(c, new Pair<>("S001", "E001"));
        assertTrue(registrations.findAll(c).isEmpty());
    }

    @Test
    @DisplayName("event fields (date, fee, college-wide NULL club) survive the round trip")
    void eventRoundTrip() throws Exception {
        events.insert(c, new Event("E002", "Sports Day", "COLLEGE", EventCategory.SPORTS,
                LocalDate.of(2027, 2, 1), "Ground", 200, 0));
        Event e1 = events.findAll(c).get(0);
        Event e2 = events.findAll(c).get(1);
        assertEquals(LocalDate.of(2027, 1, 15), e1.getDate());
        assertEquals(50.0, e1.getFee());
        assertEquals("COLLEGE", e2.getClubId());     // stored as NULL in the table
    }

    @Test
    @DisplayName("primary key: the same registration cannot be inserted twice")
    void primaryKey() throws Exception {
        Registration r = new Registration("S001", "E001", RegistrationStatus.REGISTERED);
        registrations.insert(c, r);
        assertThrows(SQLException.class, () -> registrations.insert(c, r));
    }

    @Test
    @DisplayName("foreign key: a registration for a missing event is refused")
    void foreignKey() {
        assertThrows(SQLException.class, () -> registrations.insert(c,
                new Registration("S001", "E999", RegistrationStatus.REGISTERED)));
    }

    @Test
    @DisplayName("CHECK constraint: a rating of 6 stars is refused")
    void checkConstraint() {
        Event e = new Event("E001", "x", "K001", EventCategory.TECHNICAL, LocalDate.now(), "v", 1, 0);
        assertThrows(SQLException.class, () -> {
            e.addRating("S001", 6);
            events.saveWaitlistsAndRatings(c, java.util.Collections.singletonList(e));
        });
    }

    @Test
    @DisplayName("ON DELETE CASCADE: deleting a club deletes its events and registrations")
    void cascade() throws Exception {
        registrations.insert(c, new Registration("S001", "E001", RegistrationStatus.REGISTERED));
        clubs.delete(c, "K001");
        assertTrue(events.findAll(c).isEmpty());
        assertTrue(registrations.findAll(c).isEmpty());
    }
}
