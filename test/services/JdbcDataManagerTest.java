package services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import db.DatabaseManager;
import models.EventCategory;
import models.RegistrationStatus;
import models.Student;
import models.User;
import utilities.FileStore;

/**
 * Integration tests: business logic + JDBC + database together. Every test saves through
 * JdbcDataManager, then loads into a brand-new CampusService and checks the data came back.
 */
@DisplayName("JdbcDataManager: integration of services and database")
class JdbcDataManagerTest {
    @TempDir
    Path folder;

    private NotificationDispatcher dispatcher;

    @BeforeEach
    void setUp() throws Exception {
        dispatcher = new NotificationDispatcher();
        dispatcher.start();
        DatabaseManager.init(folder.toString());
    }

    @AfterEach
    void tearDown() {
        dispatcher.shutdown();
        DatabaseManager.closeConnection();
    }

    private CampusService loadFresh() throws Exception {
        CampusService service = new CampusService(dispatcher);
        new JdbcDataManager(new FileStore(folder.toString()), service).load();
        return service;
    }

    private void save(CampusService service) throws Exception {
        service.flushNotifications();
        new JdbcDataManager(new FileStore(folder.toString()), service).save();
    }

    @Test
    @DisplayName("first run creates the sample data in the database and the text backup")
    void firstRun() throws Exception {
        CampusService s = loadFresh();
        assertEquals(5, s.users.size());
        assertTrue(Files.exists(folder.resolve("college.db")));
        assertTrue(Files.exists(folder.resolve("users.txt")));
        assertEquals("Asha Rao", loadFresh().login("S001", "stud123").getName());  // read back from DB
    }

    @Test
    @DisplayName("new student, registration and waiting list are saved and reloaded")
    void createAndReload() throws Exception {
        CampusService s = loadFresh();
        Student priya = s.registerStudent("Priya Nair", "priya@college.edu", "secret1", 3, 'C');
        Student ken = s.registerStudent("Ken Paul", "ken@college.edu", "secret1");
        s.register("S001", "E001");
        s.register(priya.getId(), "E001");
        s.joinWaitlist(ken, s.findEvent("E001"));
        save(s);

        CampusService r = loadFresh();
        assertEquals("Priya Nair", r.login("priya@college.edu", "secret1").getName());
        assertEquals(2, r.findEvent("E001").getRegisteredCount());
        assertEquals(RegistrationStatus.WAITLISTED, r.findRegistration(ken.getId(), "E001").getStatus());
        assertEquals(java.util.Collections.singletonList(ken.getId()), r.findEvent("E001").getWaitlistIds());
    }

    @Test
    @DisplayName("updates (event details, attendance, rating) are saved")
    void updateAndReload() throws Exception {
        CampusService s = loadFresh();
        User admin = s.login("A001", "admin123");
        s.updateEvent(admin, "E003", "Annual Fest 2027", null, "Main Hall");
        s.rateEvent((Student) s.findUser("S001"), "E005", 4);
        save(s);

        CampusService r = loadFresh();
        assertEquals("Annual Fest 2027", r.findEvent("E003").getName());
        assertEquals("Main Hall", r.findEvent("E003").getVenue());
        assertEquals(4.0f, r.findEvent("E005").averageRating());
        assertEquals(RegistrationStatus.ATTENDED, r.findRegistration("S001", "E005").getStatus());
    }

    @Test
    @DisplayName("deleting a club removes it and its events from the database")
    void deleteAndReload() throws Exception {
        CampusService s = loadFresh();
        User admin = s.login("A001", "admin123");
        s.createEvent(admin, "K002", "Drama Night", EventCategory.CULTURAL,
                LocalDate.now().plusDays(9), "Auditorium", 80);
        save(s);
        s.deleteClub(admin, "K002");
        save(s);

        CampusService r = loadFresh();
        assertNull(r.clubs.find("K002"));
        assertTrue(r.events.all().stream().noneMatch(e -> e.getClubId().equals("K002")));
    }

    @Test
    @DisplayName("notifications (inbox) keep their order after reload")
    void inboxOrder() throws Exception {
        CampusService s = loadFresh();
        User admin = s.login("A001", "admin123");
        s.announce(admin, "COLLEGE", "first message");
        s.announce(admin, "COLLEGE", "second message");
        save(s);

        User asha = loadFresh().findUser("S001");
        assertEquals("COLLEGE: Second message.", asha.getInbox().get(0));   // newest first
        assertEquals("COLLEGE: First message.", asha.getInbox().get(1));
    }
}
