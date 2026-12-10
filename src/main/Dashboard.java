package main;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.List;

import exceptions.AppException;
import exceptions.DataFileException;
import models.Club;
import models.ClubStatus;
import models.Event;
import models.EventCategory;
import models.User;
import services.CampusService;
import services.DataManager;
import utilities.ConsoleInput;

/** Common menu loop. Each role overrides menu() and handle(). */
public abstract class Dashboard {
    protected final CampusService service;
    protected final ConsoleInput in;
    private final DataManager data;

    protected Dashboard(CampusService service, DataManager data, ConsoleInput in) {
        this.service = service;
        this.data = data;
        this.in = in;
    }

    protected abstract User user();

    protected abstract String[] menu();

    protected abstract void handle(int choice) throws AppException;

    /** final: subclasses fill in the steps but cannot change the loop. */
    public final void run() {
        System.out.println("\nWelcome, " + user().getProfile());
        while (true) {
            service.flushNotifications();
            String[] options = menu();
            System.out.println("\n--- " + user().getRole() + " MENU ---");
            for (int i = 0; i < options.length; i++) {
                System.out.println((i + 1) + ". " + options[i]);
            }
            System.out.println("0. Logout");
            int choice = in.number("Choice", 0, options.length);
            if (choice == 0) {
                return;
            }
            try {
                try {                                   // nested try
                    handle(choice);
                } finally {                             // runs on success and failure
                    service.flushNotifications();
                    data.save();
                }
            } catch (DataFileException e) {             // most specific first
                System.out.println("Storage problem: " + e.getMessage());
            } catch (AppException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IllegalArgumentException e) {      // built-in exception
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
    }

    // ----- helpers shared by the dashboards -----

    protected <T> void printAll(String title, Iterable<T> items) {   // generic method
        System.out.println("\n" + title);
        Iterator<T> iterator = items.iterator();
        if (!iterator.hasNext()) {
            System.out.println("  (none)");
        }
        while (iterator.hasNext()) {
            System.out.println("  " + iterator.next());
        }
    }

    protected void printEvents(String title, List<Event> events) {
        System.out.println("\n" + title);
        if (events.isEmpty()) {
            System.out.println("  (none)");
        }
        for (Event event : events) {
            System.out.println("  " + event.describe());
        }
    }

    protected void printClubs(boolean approvedOnly) {
        System.out.println("\nClubs");
        for (Club club : service.clubsByName().values()) {
            if (!approvedOnly || club.getStatus() == ClubStatus.APPROVED) {
                System.out.println("  " + club.describe());
            }
        }
    }

    protected EventCategory askCategory(boolean allowAll) {
        EventCategory[] values = EventCategory.values();
        for (int i = 0; i < values.length; i++) {
            System.out.println("  " + (i + 1) + ". " + values[i].getLabel());
        }
        int choice = in.number(allowAll ? "Category, 0 for all" : "Category",
                allowAll ? 0 : 1, values.length);
        return choice == 0 ? null : values[choice - 1];
    }

    protected void createEvent(String clubId) throws AppException {
        String name = in.required("Event name");
        EventCategory category = askCategory(false);
        Event event = service.createEvent(user(), clubId, name, category,
                in.date("Date"), in.required("Venue"),
                in.number("Capacity", 1, Event.MAX_CAPACITY), in.amount("Fee (0 if free)"));
        System.out.println("Created " + event.describe());
    }

    protected void updateEvent() throws AppException {
        String eventId = in.id("Event ID");
        service.findEvent(eventId);
        System.out.println("Press Enter to keep the current value.");
        String name = in.text("New name");
        String date = in.text("New date (YYYY-MM-DD)");
        String venue = in.text("New venue");
        try {
            service.updateEvent(user(), eventId, name,
                    date.isEmpty() ? null : LocalDate.parse(date), venue);
            System.out.println("Updated.");
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date, nothing changed.");
        }
    }

    protected void viewParticipants() throws AppException {
        Event event = service.findEvent(in.id("Event ID"));
        if (!service.canManage(user(), event.getClubId())) {
            System.out.println("You can only view your own club's events.");
            return;
        }
        System.out.println("\nParticipants of " + event.getName());
        for (String id : event.getParticipantIds()) {
            System.out.println("  " + service.findUser(id) + " ["
                    + service.findRegistration(id, event.getId()).getStatus() + "]");
        }
        System.out.println("Waiting list: " + event.getWaitlistIds());
    }
}
