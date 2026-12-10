package exceptions;

/**
 * Thrown when a JDBC / SQL operation fails. It extends DataFileException so every place that
 * already handles storage problems (save() and load() callers) handles database problems too.
 */
public class DatabaseException extends DataFileException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
