package pos.repository;

/**
 * Unchecked wrapper for persistence errors. Legacy code swallowed IOExceptions
 * with e.printStackTrace(), so the user never learned that saving had failed.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
