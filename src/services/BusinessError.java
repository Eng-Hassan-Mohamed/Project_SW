package services;

// Thrown when a business rule is violated (the message is shown to the user).
public class BusinessError extends RuntimeException {
    public BusinessError(String message) {
        super(message);
    }
}
