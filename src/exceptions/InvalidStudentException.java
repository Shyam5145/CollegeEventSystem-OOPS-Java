package exceptions;

/** Thrown when a student ID or student detail is invalid. */
public class InvalidStudentException extends AppException {
    private static final long serialVersionUID = 1L;

    public InvalidStudentException(String message) {
        super(message);
    }
}
