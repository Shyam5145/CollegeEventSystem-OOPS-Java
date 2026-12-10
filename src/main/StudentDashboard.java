package main;

import exceptions.AppException;
import exceptions.EventFullException;
import models.Event;
import models.Registration;
import models.Student;
import models.User;
import services.CampusService;
import services.DataManager;
import utilities.ConsoleInput;

public class StudentDashboard extends Dashboard {
    private final Student student;

    public StudentDashboard(Student student, CampusService service, DataManager data,
                            ConsoleInput in) {
        super(service, data, in);
        this.student = student;
    }

    @Override
    protected User user() {
        return student;
    }

    @Override
    protected String[] menu() {
        return new String[] {"View clubs", "Join a club", "Upcoming events",
            "Search / filter events", "Register for an event", "Cancel a registration",
            "My events", "Announcements", "My notifications", "Rate an attended event"};
    }

    @Override
    protected void handle(int choice) throws AppException {
        switch (choice) {
            case 1:
                printClubs(true);
                break;
            case 2:
                printClubs(true);
                service.joinClub(student, in.id("Club ID"));
                System.out.println("You joined the club.");
                break;
            case 3:
                printEvents("Upcoming events", service.upcomingEvents());
                break;
            case 4:
                String keyword = in.text("Keyword (Enter for any)");
                printEvents("Results", service.search(keyword, askCategory(true)));
                break;
            case 5:
                register();
                break;
            case 6:
                service.cancelRegistration(student, in.id("Event ID"));
                System.out.println("Cancelled.");
                break;
            case 7:
                showMyEvents();
                break;
            case 8:
                printAll("Announcements", service.announcementsFor(student));
                break;
            case 9:
                printAll("Notifications", student.getInbox());
                break;
            default:
                showMyEvents();
                service.rateEvent(student, in.id("Event ID"), in.number("Stars", 1, 5));
                System.out.println("Thanks for the feedback.");
        }
    }

    private void register() throws AppException {
        printEvents("Upcoming events", service.upcomingEvents());
        Event event = service.findEvent(in.id("Event ID"));
        try {
            System.out.println(service.register(student, event));
        } catch (EventFullException e) {
            System.out.println(e.getMessage());
            if (in.required("Join the waiting list? (y/n)").equalsIgnoreCase("y")) {
                System.out.println("Waiting list position: " + service.joinWaitlist(student, event));
            }
        }
    }

    private void showMyEvents() throws AppException {
        System.out.println("\nMy events");
        for (Registration r : service.registrationsOf(student.getId())) {
            System.out.println("  " + r.getStatus() + "  " + service.findEvent(r.getEventId()).describe());
        }
    }
}
