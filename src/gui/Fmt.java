package gui;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import models.Announcement;
import models.Club;
import models.Event;
import services.CampusService;

/** Formatting helpers and small value types shared by the table screens. */
final class Fmt {
    private Fmt() {
    }

    /** A fee that sorts as a number but prints as "Free" or "Rs.100.00". */
    static final class Money implements Comparable<Money> {
        final double amount;

        Money(double amount) {
            this.amount = amount;
        }

        @Override
        public int compareTo(Money other) {
            return Double.compare(amount, other.amount);
        }

        @Override
        public String toString() {
            return amount == 0 ? "Free" : String.format("Rs.%.2f", amount);
        }
    }

    /** Seats taken out of capacity. The table draws it as a bar. */
    static final class Seats implements Comparable<Seats> {
        final int taken;
        final int capacity;

        Seats(int taken, int capacity) {
            this.taken = taken;
            this.capacity = capacity;
        }

        double ratio() {
            return capacity == 0 ? 0 : (double) taken / capacity;
        }

        @Override
        public int compareTo(Seats other) {
            return Double.compare(ratio(), other.ratio());
        }

        @Override
        public String toString() {
            return taken + " / " + capacity;
        }
    }

    /** A combo box entry: an ID with a readable label. */
    static final class Option {
        final String id;
        final String label;

        Option(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    static final String[] EVENT_COLUMNS = {"ID", "Event", "Club", "Category", "Date", "Venue",
        "Fee", "Seats", "Rating", "Status"};

    /** Club ID to club name, plus the college-wide pseudo club. */
    static Map<String, String> clubNames(CampusService service) {
        Map<String, String> names = new HashMap<>();
        for (Club club : service.clubsByName().values()) {
            names.put(club.getId(), club.getName());
        }
        names.put(Announcement.COLLEGE, "College-wide");
        return names;
    }

    static String eventStatus(Event event) {
        if (event.isPast()) {
            return "Completed";
        } else if (event.isFull()) {
            return "Full";
        } else if (event.getDate().equals(LocalDate.now())) {
            return "Today";
        }
        return "Open";
    }

    static String rating(Event event) {
        List<String> entries = event.getRatingEntries();
        return entries.isEmpty() ? "-" : String.format("%.1f / 5 (%d)", event.averageRating(),
                entries.size());
    }

    /** One table row for an event. The extra last cell is describe(), used for the detail line. */
    static Object[] eventRow(Event event, Map<String, String> clubs) {
        String club = clubs.get(event.getClubId());
        return new Object[] {event.getId(), event.getName(), club == null ? "-" : club,
            event.getCategory().getLabel(), event.getDate(), event.getVenue(),
            new Money(event.getFee()),
            new Seats(event.getRegisteredCount(), event.getCapacity()),
            rating(event), eventStatus(event), event.describe()};
    }

    static String[] categoryOptions() {
        models.EventCategory[] all = models.EventCategory.values();
        String[] options = new String[all.length + 1];
        options[0] = "All categories";
        for (int i = 0; i < all.length; i++) {
            options[i + 1] = all[i].getLabel();
        }
        return options;
    }

    static String initial(String name) {
        return name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
    }
}
