package chat;

/**
 * Defines the notification callback for entities that can receive messages.
 * Corresponds to «interface» Notifiable in the Group 8 UML Class Diagram.
 */
public interface Notifiable {
    void onReceive(Message msg);
}
