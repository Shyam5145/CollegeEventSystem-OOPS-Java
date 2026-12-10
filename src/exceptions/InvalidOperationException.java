package exceptions;

/** Thrown when an action breaks a business rule or permission. */
public class InvalidOperationException extends AppException {
    private static final long serialVersionUID = 1L;

    public InvalidOperationException(String message) {
        super(message);
    }
}
