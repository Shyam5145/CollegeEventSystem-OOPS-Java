package models;

import java.time.LocalDate;

public class Announcement {
    /** Club ID used for announcements and events that belong to the whole college. */
    public static final String COLLEGE = "COLLEGE";

    private final String clubId;
    private final LocalDate date;
    private final String message;

    public Announcement(String clubId, LocalDate date, String message) {
        this.clubId = clubId;
        this.date = date;
        this.message = message;
    }

    public String getClubId() {
        return clubId;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getMessage() {
        return message;
    }
}
