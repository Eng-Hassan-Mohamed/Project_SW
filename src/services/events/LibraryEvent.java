package services.events;

/**
 * Domain event published by LibraryService when notable actions occur (Observer Pattern).
 */
public class LibraryEvent {

    public enum Type {
        BOOK_ADDED,
        BOOK_ISSUED,
        BOOK_RETURNED,
        MEMBER_REGISTERED
    }

    public final Type type;
    public final String message;
    public final int entityId;

    public LibraryEvent(Type type, String message, int entityId) {
        this.type = type;
        this.message = message;
        this.entityId = entityId;
    }
}
