package exceptions;

/** Thrown when a club ID does not match a usable club. */
public class ClubNotFoundException extends AppException {
    private static final long serialVersionUID = 1L;

    public ClubNotFoundException(String message) {
        super(message);
    }
}
