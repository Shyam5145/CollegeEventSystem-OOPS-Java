package models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;
import interfaces.Manageable;
import interfaces.Registrable;

/**
 * An event with limited seats. Every method that touches the seat list is
 * synchronized, so two threads can never both take the last seat.
 */
public class Event implements Manageable, Registrable {
    public static final int MAX_CAPACITY = 500;    // final constant
    private static int objectsCreated = 0;

    private final String id;
    private String name;
    private final String clubId;
    private EventCategory category;
    private LocalDate date;
    private String venue;
    private int capacity;
    private final double fee;

    private final Set<String> participants = new LinkedHashSet<>(); // HashSet that keeps order
    private final Queue<String> waitlist = new LinkedList<>();      // first come, first served

    private final int[] ratings = new int[MAX_CAPACITY];           // one-dimensional array
    private int ratingCount = 0;
    private final Set<String> raters = new LinkedHashSet<>();

    public Event(String id, String name, String clubId, EventCategory category,
                 LocalDate date, String venue, int capacity, double fee) {
        this.id = id;
        this.name = name;
        this.clubId = clubId;
        this.category = category;
        this.date = date;
        this.venue = venue;
        this.capacity = capacity;
        this.fee = fee;
        objectsCreated++;
    }

    @Override
    public synchronized void register(String studentId)
            throws EventFullException, DuplicateRegistrationException {
        if (participants.contains(studentId)) {
            throw new DuplicateRegistrationException(studentId + " is already registered for " + name);
        }
        if (isFull()) {
            throw new EventFullException(name + " is full (" + capacity + " seats)");
        }
        participants.add(studentId);
        waitlist.remove(studentId);
    }

    @Override
    public synchronized boolean cancel(String studentId) {
        return participants.remove(studentId);
    }

    /** Adds to the waiting queue; returns the position in the queue. */
    public synchronized int joinWaitlist(String studentId) throws DuplicateRegistrationException {
        if (participants.contains(studentId) || waitlist.contains(studentId)) {
            throw new DuplicateRegistrationException("Already registered or waitlisted");
        }
        waitlist.offer(studentId);
        return waitlist.size();
    }

    public synchronized boolean leaveWaitlist(String studentId) {
        return waitlist.remove(studentId);
    }

    /** Moves the first waiting student into a free seat. Returns null if nobody moved. */
    public synchronized String promoteNext() {
        if (isFull() || waitlist.isEmpty()) {
            return null;
        }
        String next = waitlist.poll();
        participants.add(next);
        return next;
    }

    /** Used when loading saved data and when undoing a delete. */
    public synchronized void restoreSeat(String studentId) {
        participants.add(studentId);
    }

    public synchronized void addRating(String studentId, int stars)
            throws DuplicateRegistrationException {
        if (!raters.add(studentId)) {
            throw new DuplicateRegistrationException("You have already rated this event");
        }
        ratings[ratingCount++] = stars;
    }

    public synchronized float averageRating() {
        if (ratingCount == 0) {
            return 0.0f;
        }
        int total = 0;
        for (int i = 0; i < ratingCount; i++) {
            total += ratings[i];
        }
        return (float) total / ratingCount;    // cast to avoid integer division
    }

    public synchronized List<String> getParticipantIds() {
        return new ArrayList<>(participants);
    }

    public synchronized List<String> getWaitlistIds() {
        return new ArrayList<>(waitlist);
    }

    /** Rater IDs and their stars, in the same order, for saving to file. */
    public synchronized List<String> getRatingEntries() {
        List<String> entries = new ArrayList<>();
        int i = 0;
        for (String rater : raters) {
            entries.add(rater + ":" + ratings[i++]);
        }
        return entries;
    }

    @Override
    public synchronized int getRegisteredCount() {
        return participants.size();
    }

    @Override
    public synchronized int getCapacity() {
        return capacity;
    }

    public synchronized void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public static int getObjectsCreated() {
        return objectsCreated;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    public String getClubId() {
        return clubId;
    }

    public EventCategory getCategory() {
        return category;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getVenue() {
        return venue;
    }

    public double getFee() {
        return fee;
    }

    public void update(String name, LocalDate date, String venue) {
        this.name = name;
        this.date = date;
        this.venue = venue;
    }

    public boolean isPast() {
        return date.isBefore(LocalDate.now());
    }

    @Override
    public String getSummary() {
        String price = fee == 0 ? "Free" : String.format("Rs.%.2f", fee);
        String rating = ratingCount == 0 ? "" : String.format(", rated %.1f/5", averageRating());
        return category.getLabel() + " | " + date + " | " + venue + " | " + price + " | "
                + getRegisteredCount() + "/" + getCapacity() + " seats filled" + rating
                + (isPast() ? " (over)" : "");
    }
}
