package main;

import exceptions.AppException;
import models.Administrator;
import models.Announcement;
import models.Club;
import models.ClubStatus;
import models.User;
import services.CampusService;
import services.ConcurrencyDemo;
import services.DataManager;
import utilities.ConsoleInput;

public class AdminDashboard extends Dashboard {
    private final Administrator admin;

    public AdminDashboard(Administrator admin, CampusService service, DataManager data,
                          ConsoleInput in) {
        super(service, data, in);
        this.admin = admin;
    }

    @Override
    protected User user() {
        return admin;
    }

    @Override
    protected String[] menu() {
        return new String[] {"View clubs", "Add club", "Update club", "Delete club",
            "Approve/reject club requests", "Add coordinator", "View students", "View all events",
            "Create event", "Update event", "Delete event", "Change event capacity",
            "View participants", "Mark attendance", "Send announcement", "Activity report",
            "Undo last action", "Run multithreading demo"};
    }

    @Override
    protected void handle(int choice) throws AppException {
        switch (choice) {
            case 1:
                printClubs(false);
                break;
            case 2:
                printAll("Coordinators", service.coordinators());
                Club club = service.createClub(admin, in.required("Club name"),
                        in.required("Description"), in.id("Coordinator ID"));
                System.out.println("Added " + club.getId());
                break;
            case 3:
                service.updateClub(admin, in.id("Club ID"),
                        in.text("New name (Enter to keep)"),
                        in.text("New description (Enter to keep)"));
                System.out.println("Updated.");
                break;
            case 4:
                service.deleteClub(admin, in.id("Club ID"));
                System.out.println("Deleted (use Undo to restore).");
                break;
            case 5:
                reviewRequests();
                break;
            case 6:
                System.out.println("Added " + service.addCoordinator(admin, in.required("Name"),
                        in.required("Email"), in.required("Password")));
                break;
            case 7:
                printAll("Students", service.students());
                break;
            case 8:
                printEvents("All events", service.eventsByDate());
                printAll("Event names A-Z", service.sortedEventNames());
                break;
            case 9:
                printClubs(true);
                createEvent(in.id("Club ID (or COLLEGE)"));
                break;
            case 10:
                updateEvent();
                break;
            case 11:
                service.deleteEvent(admin, in.id("Event ID"));
                System.out.println("Deleted (use Undo to restore).");
                break;
            case 12:
                service.changeCapacity(admin, in.id("Event ID"), in.number("New capacity", 1, models.Event.MAX_CAPACITY));
                System.out.println("Capacity changed.");
                break;
            case 13:
                viewParticipants();
                break;
            case 14:
                service.markAttendance(admin, in.id("Event ID"), in.id("Student ID"),
                        in.required("Present? (y/n)").equalsIgnoreCase("y"));
                System.out.println("Saved.");
                break;
            case 15:
                service.announce(admin, Announcement.COLLEGE, in.required("Message"));
                System.out.println("Announcement sent.");
                break;
            case 16:
                printAll("Activity report", service.activityReport());
                break;
            case 17:
                System.out.println(service.undo(admin));
                break;
            default:
                ConcurrencyDemo.run(10, 3);
        }
    }

    private void reviewRequests() throws AppException {
        boolean found = false;
        for (Club club : service.clubsByName().values()) {
            if (club.getStatus() == ClubStatus.PENDING) {
                System.out.println("  " + club.describe());
                found = true;
            }
        }
        if (!found) {
            System.out.println("No pending requests.");
            return;
        }
        String clubId = in.id("Club ID");
        service.reviewClub(admin, clubId, in.required("Approve? (y/n)").equalsIgnoreCase("y"));
        System.out.println("Done.");
    }
}
