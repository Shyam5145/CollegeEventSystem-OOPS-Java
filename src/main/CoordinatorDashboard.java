package main;

import exceptions.AppException;
import models.Club;
import models.ClubCoordinator;
import models.User;
import services.CampusService;
import services.DataManager;
import utilities.ConsoleInput;

public class CoordinatorDashboard extends Dashboard {
    private final ClubCoordinator coordinator;

    public CoordinatorDashboard(ClubCoordinator coordinator, CampusService service,
                                DataManager data, ConsoleInput in) {
        super(service, data, in);
        this.coordinator = coordinator;
    }

    @Override
    protected User user() {
        return coordinator;
    }

    @Override
    protected String[] menu() {
        return new String[] {"My clubs and members", "Request a new club", "Update my club",
            "My events", "Create event", "Update event", "Delete event", "Change event capacity",
            "View participants", "Mark attendance", "Send announcement", "My notifications"};
    }

    @Override
    protected void handle(int choice) throws AppException {
        switch (choice) {
            case 1:
                showMyClubs();
                break;
            case 2:
                Club club = service.createClub(coordinator, in.required("Club name"),
                        in.required("Description"), coordinator.getId());
                System.out.println("Request " + club.getId() + " sent to the administrator.");
                break;
            case 3:
                showMyClubs();
                service.updateClub(coordinator, in.id("Club ID"),
                        in.text("New name (Enter to keep)"),
                        in.text("New description (Enter to keep)"));
                System.out.println("Updated.");
                break;
            case 4:
                printEvents("My events", service.eventsManagedBy(coordinator));
                break;
            case 5:
                showMyClubs();
                createEvent(in.id("Club ID"));
                break;
            case 6:
                updateEvent();
                break;
            case 7:
                service.deleteEvent(coordinator, in.id("Event ID"));
                System.out.println("Deleted.");
                break;
            case 8:
                service.changeCapacity(coordinator, in.id("Event ID"),
                        in.number("New capacity", 1, models.Event.MAX_CAPACITY));
                System.out.println("Capacity changed.");
                break;
            case 9:
                viewParticipants();
                break;
            case 10:
                service.markAttendance(coordinator, in.id("Event ID"), in.id("Student ID"),
                        in.required("Present? (y/n)").equalsIgnoreCase("y"));
                System.out.println("Saved.");
                break;
            case 11:
                showMyClubs();
                service.announce(coordinator, in.id("Club ID"), in.required("Message"));
                System.out.println("Announcement sent to members.");
                break;
            default:
                printAll("Notifications", coordinator.getInbox());
        }
    }

    private void showMyClubs() {
        System.out.println("\nMy clubs");
        for (Club club : service.clubsByName().values()) {
            if (service.canManage(coordinator, club.getId())) {
                System.out.println("  " + club.describe());
                System.out.println("    members: " + club.getSortedMemberIds());
            }
        }
    }
}
