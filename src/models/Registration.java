package models;

public class Registration {
    private final String studentId;
    private final String eventId;
    private RegistrationStatus status;

    public Registration(String studentId, String eventId, RegistrationStatus status) {
        this.studentId = studentId;
        this.eventId = eventId;
        this.status = status;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getEventId() {
        return eventId;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public void setStatus(RegistrationStatus status) {
        this.status = status;
    }
}
