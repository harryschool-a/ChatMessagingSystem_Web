package chat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extension facade class that manages users and chat rooms across the system.
 * Keeps User and ChatRoom decoupled while providing registration, lookup,
 * duplicate private-chat prevention, and unread summary helpers.
 */
public class ChatSystem {
    private final Map<String, User> users;
    private final Map<String, ChatRoom> rooms;
    private int userSeq;
    private int privateSeq;
    private int groupSeq;

    public ChatSystem() {
        this.users = new LinkedHashMap<>();
        this.rooms = new LinkedHashMap<>();
        this.userSeq = 0;
        this.privateSeq = 0;
        this.groupSeq = 0;
    }

    public User registerUser(String name) {
        String userId = "U" + (++userSeq);
        User user = new User(userId, name);
        users.put(userId, user);
        return user;
    }

    public User getUserById(String userId) {
        if (userId == null) {
            return null;
        }
        return users.get(userId.trim().toUpperCase());
    }

    public Collection<User> getAllUsers() {
        return Collections.unmodifiableCollection(users.values());
    }

    /**
     * Creates a PrivateChat between two users, or returns the existing one if it already exists.
     */
    public PrivateChat createPrivateChat(User u1, User u2) {
        for (ChatRoom room : rooms.values()) {
            if (room instanceof PrivateChat) {
                PrivateChat existing = (PrivateChat) room;
                if (existing.hasParticipants(u1, u2)) {
                    return existing;
                }
            }
        }
        String chatId = "P" + (++privateSeq);
        PrivateChat chat = new PrivateChat(chatId, u1, u2);
        rooms.put(chatId, chat);
        return chat;
    }

    public GroupChat createGroupChat(String groupName, User admin, List<User> initialMembers) {
        String chatId = "G" + (++groupSeq);
        GroupChat group = new GroupChat(chatId, groupName, admin, initialMembers);
        rooms.put(chatId, group);
        return group;
    }

    public ChatRoom getRoomById(String chatId) {
        if (chatId == null) {
            return null;
        }
        return rooms.get(chatId.trim().toUpperCase());
    }

    public List<ChatRoom> getRoomsForUser(User u) {
        List<ChatRoom> result = new ArrayList<>();
        if (u == null) {
            return result;
        }
        for (ChatRoom room : rooms.values()) {
            if (room.isMember(u)) {
                result.add(room);
            }
        }
        return result;
    }

    public int getTotalUnreadCount(User u) {
        int total = 0;
        for (ChatRoom room : getRoomsForUser(u)) {
            total += room.getUnreadCount(u);
        }
        return total;
    }
}
