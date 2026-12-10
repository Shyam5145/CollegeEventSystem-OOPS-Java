package models;

public enum RegistrationStatus {
    REGISTERED, WAITLISTED, CANCELLED, ATTENDED, ABSENT;

    /** True if this registration occupies a seat. */
    public boolean holdsSeat() {
        return this == REGISTERED || this == ATTENDED || this == ABSENT;
    }
}
