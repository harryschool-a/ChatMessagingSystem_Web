package chat;

import java.util.List;

/**
 * Defines the core messaging operations supported by a chat room.
 * Corresponds to «interface» MessageService in the Group 8 UML Class Diagram.
 */
public interface MessageService {
    void send(User u, String txt);

    boolean edit(User u, String id, String txt);

    boolean delete(User u, String id);

    List<Message> viewHistory(User u);
}
