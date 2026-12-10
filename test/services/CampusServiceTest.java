package services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;
import exceptions.InvalidLoginException;
import exceptions.InvalidOperationException;
import exceptions.InvalidStudentException;
import models.ClubStatus;
import models.Event;
import models.EventCategory;
import models.RegistrationStatus;
import models.Student;
import models.User;
import utilities.FileStore;

/**
 * Module tests of the business rules. Each test starts from the same sample data the app
 * creates on its first run: A001/admin123, C001-C002/coord123, S001-S002/stud123,
 * clubs K001-K003, events E001 (2 seats) ... E005 (finished, S001 attended).
 */
@DisplayName("CampusService: business rules")
class CampusServiceTest {
    @TempDir
    Path folder;

    private NotificationDispatcher dispatcher;
    private CampusService service;
    private User admin;

    @BeforeEach
    void setUp() throws Exception {
        dispatcher = new NotificationDispatcher();
        dispatcher.start();
        service = new CampusService(dispatcher);
        new DataManager(new FileStore(folder.toString()), service).load();   // creates sample data
        admin = service.login("A001", "admin123");
    }

    @AfterEach
    void tearDown() {
        dispatcher.shutdown();
    }

    // ---------- accounts ----------

    @Test
    @DisplayName("login works with ID or email, any letter case")
    void loginOk() throws Exception {
        assertEquals("S001", service.login("S001", "stud123").getId());
        assertEquals("S001", service.login("ASHA@college.edu", "stud123").getId());
    }

    @Test
    @DisplayName("wrong password or unknown user is refused with the same error")
    void loginFails() {
        InvalidLoginException wrongPassword = assertThrows(InvalidLoginException.class,
                () -> service.login("S001", "nope"));
        InvalidLoginException unknown = assertThrows(InvalidLoginException.class,
                () -> service.login("S999", "stud123"));
        assertEquals(wrongPassword.getMessage(), unknown.getMessage());
    }

    @Test
    @DisplayName("sign-up gets the next ID and tidies the name and email")
    void signUp() throws Exception {
        Student s = service.registerStudent("  priya  NAIR ", "Priya@College.edu", "secret1", 3, 'b');
        assertEquals("S003", s.getId());
        assertEquals("Priya Nair", s.getName());
        assertEquals("priya@college.edu", s.getEmail());
        assertEquals('B', s.getSection());
    }

    @Test
    @DisplayName("sign-up rejects bad name, email, password, year and section")
    void signUpValidation() {
        assertThrows(InvalidStudentException.class,
                () -> service.registerStudent("Al", "al@college.edu", "secret1"));
        assertThrows(InvalidStudentException.class,
                () -> service.registerStudent("Priya", "priya.college.edu", "secret1"));
        assertThrows(InvalidStudentException.class,
                () -> service.registerStudent("Priya", "priya@college.edu", "12345"));
        assertThrows(InvalidStudentException.class,
                () -> service.registerStudent("Priya", "priya@college.edu", "secret1", 5, 'A'));
        assertThrows(InvalidStudentException.class,
                () -> service.registerStudent("Priya", "priya@college.edu", "secret1", 2, '7'));
    }

    @Test
    @DisplayName("sign-up refuses an email that is already used")
    void duplicateEmail() {
        assertThrows(DuplicateRegistrationException.class,
                () -> service.registerStudent("Another Asha", "asha@college.edu", "secret1"));
    }

    // ---------- registration ----------

    @Test
    @DisplayName("registration fills the event, then reports it full")
    void registerUntilFull() throws Exception {
        Student extra = service.registerStudent("Priya Nair", "priya@college.edu", "secret1");
        service.register("S001", "E001");
        service.register("S002", "E001");
        assertEquals(RegistrationStatus.REGISTERED, service.findRegistration("S001", "E001").getStatus());
        assertThrows(EventFullException.class, () -> service.register(extra.getId(), "E001"));
    }

    @Test
    @DisplayName("cancelling a seat promotes the first student on the waiting list")
    void cancelPromotesWaitlist() throws Exception {
        Student waiting = service.registerStudent("Priya Nair", "priya@college.edu", "secret1");
        service.register("S001", "E001");
        service.register("S002", "E001");
        service.joinWaitlist(waiting, service.findEvent("E001"));
        assertEquals(RegistrationStatus.WAITLISTED,
                service.findRegistration(waiting.getId(), "E001").getStatus());

        service.cancelRegistration((Student) service.findUser("S001"), "E001");

        assertEquals(RegistrationStatus.CANCELLED, service.findRegistration("S001", "E001").getStatus());
        assertEquals(RegistrationStatus.REGISTERED,
                service.findRegistration(waiting.getId(), "E001").getStatus());
        service.flushNotifications();
        assertTrue(waiting.getInbox().get(0).contains("seat opened up"));
    }

    @Test
    @DisplayName("cannot register for an event that is already over")
    void pastEvent() {
        assertThrows(InvalidOperationException.class, () -> service.register("S002", "E005"));
    }

    @Test
    @DisplayName("only students who attended can rate, and only 1 to 5 stars")
    void rating() throws Exception {
        Student asha = (Student) service.findUser("S001");    // attended E005
        Student john = (Student) service.findUser("S002");    // did not
        assertThrows(InvalidOperationException.class, () -> service.rateEvent(john, "E005", 4));
        assertThrows(InvalidOperationException.class, () -> service.rateEvent(asha, "E005", 6));
        service.rateEvent(asha, "E005", 5);
        assertEquals(5.0f, service.findEvent("E005").averageRating());
    }

    // ---------- clubs, events, permissions ----------

    @Test
    @DisplayName("students cannot create clubs; coordinators' clubs wait for approval")
    void clubPermissions() throws Exception {
        User student = service.login("S001", "stud123");
        User coordinator = service.login("C001", "coord123");
        assertThrows(InvalidOperationException.class,
                () -> service.createClub(student, "Chess Club", "Board games", "C001"));
        assertEquals(ClubStatus.PENDING,
                service.createClub(coordinator, "Chess Club", "Board games", "C001").getStatus());
        assertEquals(ClubStatus.APPROVED,
                service.createClub(admin, "Robotics Club", "Robots", "C001").getStatus());
    }

    @Test
    @DisplayName("a coordinator cannot create events for another coordinator's club")
    void coordinatorScope() throws Exception {
        User ravi = service.login("C001", "coord123");         // runs K001 only
        assertThrows(InvalidOperationException.class, () -> service.createEvent(ravi, "K002",
                "Dance Off", EventCategory.CULTURAL, LocalDate.now().plusDays(3), "Hall", 50));
        assertNotNull(service.createEvent(ravi, "K001", "Hackathon", EventCategory.TECHNICAL,
                LocalDate.now().plusDays(3), "Lab 1", 50));
    }

    @Test
    @DisplayName("event validation: past date and capacity limits")
    void eventValidation() {
        assertThrows(InvalidOperationException.class, () -> service.createEvent(admin, "K001",
                "Old Event", EventCategory.TECHNICAL, LocalDate.now().minusDays(1), "Lab", 10));
        assertThrows(InvalidOperationException.class, () -> service.createEvent(admin, "K001",
                "Huge Event", EventCategory.TECHNICAL, LocalDate.now().plusDays(1), "Lab",
                Event.MAX_CAPACITY + 1));
    }

    @Test
    @DisplayName("deleting an event removes its registrations; undo brings both back")
    void deleteAndUndo() throws Exception {
        service.register("S001", "E002");
        service.deleteEvent(admin, "E002");
        assertThrows(InvalidOperationException.class, () -> service.findEvent("E002"));
        assertNull(service.findRegistration("S001", "E002"));

        service.undo(admin);
        assertEquals("Git Workshop", service.findEvent("E002").getName());
        assertNotNull(service.findRegistration("S001", "E002"));
    }
}
