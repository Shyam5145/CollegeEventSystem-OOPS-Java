package interfaces;

/** Anything that can receive a notification. */
public interface Notifiable {
    void receive(String message);

    default void receiveFrom(String sender, String message) {
        receive(format(sender, message));
    }

    private String format(String sender, String message) {
        return sender.trim().toUpperCase() + ": " + message.trim();
    }
}
