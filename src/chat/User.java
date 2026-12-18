package chat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Represents a user in the chat system.
 * Implements Notifiable to receive incoming message notifications without extending ChatRoom.
 * Exists independently of ChatRoom (Aggregation).
 */
public class User implements Notifiable {
    private final String userId;
    private final String name;
    private final Map<String, LocalDateTime> lastReadMap;

    // Extension: stores unread notification previews for interactive CLI display
    private final List<String> notifications;
    private boolean liveNotificationPrint;

    public User(String userId, String name) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be empty.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("User name cannot be empty.");
        }
        this.userId = userId.trim();
        this.name = name.trim();
        this.lastReadMap = new HashMap<>();
        this.notifications = new ArrayList<>();
        this.liveNotificationPrint = false;
    }

    /**
     * Called by ChatRoom.send() when another member sends a message.
     */
    @Override
    public void onReceive(Message msg) {
        if (msg == null) {
            return;
        }
        String notice = String.format("New message from %s at %s: \"%s\" (ID: %s)",
                msg.getSender().getName(),
                msg.getFormattedTimestamp(),
                msg.getDisplayContent(),
                msg.getMsgId());
        notifications.add(notice);
        if (liveNotificationPrint) {
            System.out.println("  [Notification -> " + name + "] " + notice);
        }
    }

    /**
     * Records the latest timestamp at which this user read the specified chat room.
     */
    public void markAsRead(String chatId, LocalDateTime time) {
        if (chatId == null || time == null) {
            return;
        }
        LocalDateTime existing = lastReadMap.get(chatId);
        if (existing == null || time.isAfter(existing)) {
            lastReadMap.put(chatId, time);
        }
    }

    /**
     * Returns the last read timestamp for the given chat room, or null if never read.
     */
    public LocalDateTime getLastReadTime(String chatId) {
        return lastReadMap.get(chatId);
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    public void clearNotifications() {
        notifications.clear();
    }

    public void setLiveNotificationPrint(boolean enabled) {
        this.liveNotificationPrint = enabled;
    }

    @Override
    public String toString() {
        return name + " (" + userId + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User)) {
            return false;
        }
        User other = (User) o;
        return Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }
}
