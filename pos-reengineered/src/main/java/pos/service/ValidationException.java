package pos.service;

/** A business rule was violated; the message is safe to show to the user. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
