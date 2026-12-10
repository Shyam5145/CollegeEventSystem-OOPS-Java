package exceptions;

/** Thrown on a repeat registration, membership or account. */
public class DuplicateRegistrationException extends AppException {
    private static final long serialVersionUID = 1L;

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
