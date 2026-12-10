package exceptions;

/** Thrown when the ID/email or password is wrong. */
public class InvalidLoginException extends AppException {
    private static final long serialVersionUID = 1L;

    public InvalidLoginException(String message) {
        super(message);
    }
}
