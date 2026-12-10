package exceptions;

/** Thrown when a data file cannot be read or written. Keeps the original cause. */
public class DataFileException extends AppException {
    private static final long serialVersionUID = 1L;

    public DataFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
