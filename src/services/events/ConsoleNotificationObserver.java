package services.events;

/**
 * Concrete observer that writes library event notifications to standard output.
 */
public class ConsoleNotificationObserver implements LibraryObserver {

    @Override
    public void onEvent(LibraryEvent event) {
        if (event == null) {
            return;
        }
        System.out.println("[NOTIFICATION] " + event.type + " (#" + event.entityId + "): " + event.message);
    }
}
