package exceptions;

/** Thrown when an event has no seats left. */
public class EventFullException extends AppException {
    private static final long serialVersionUID = 1L;

    public EventFullException(String message) {
        super(message);
    }
}
