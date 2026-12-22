package services.events;

/**
 * Observer interface for subscribers interested in library domain events.
 */
public interface LibraryObserver {
    void onEvent(LibraryEvent event);
}
