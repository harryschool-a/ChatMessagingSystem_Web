package chat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class for all chat rooms (PrivateChat, GroupChat).
 * Centralizes shared state (chatId, members, messages) and reusable workflows
 * (send, edit, delete, viewHistory, getUnreadCount), while deferring delete
 * permission rules to subclasses via checkDeletePerm() (Polymorphism).
 */
public abstract class ChatRoom implements MessageService {
    protected final String chatId;
    protected final List<User> members;
    protected final List<Message> messages;

    // Extension: sequence counter for clean per-room message IDs (e.g., M1, M2, ...)
    private int messageSequence;

    protected ChatRoom(String chatId) {
        if (chatId == null || chatId.trim().isEmpty()) {
            throw new IllegalArgumentException("Chat ID cannot be empty.");
        }
        this.chatId = chatId.trim();
        this.members = new ArrayList<>();
        this.messages = new ArrayList<>();
        this.messageSequence = 0;
    }

    /**
     * Adds a user to this chat room if not already a member.
     * Subclasses such as PrivateChat override this to enforce capacity limits.
     */
    public boolean addMember(User u) {
        if (u == null || members.contains(u)) {
            return false;
        }
        return members.add(u);
    }

    /**
     * Validates sender membership, creates a new Message (Composition),
     * stores it in messages, and notifies all other members via Notifiable.onReceive().
     */
    @Override
    public void send(User u, String txt) {
        if (!isMember(u)) {
            throw new IllegalArgumentException("User " + (u == null ? "null" : u.getName())
                    + " is not a member of chat room " + chatId + ".");
        }
        if (txt == null || txt.trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty.");
        }

        LocalDateTime now = nextMonotonicTimestamp();
        String msgId = "M" + (++messageSequence);
        Message msg = new Message(msgId, u, txt, now);
        messages.add(msg);

        // Notify every member except the sender via the Notifiable interface
        for (User member : members) {
            if (!member.equals(u)) {
                Notifiable receiver = member;
                receiver.onReceive(msg);
            }
        }
    }

    /**
     * Edits a message if it exists and checkEditPerm(u, msg) passes.
     */
    @Override
    public boolean edit(User u, String id, String txt) {
        if (txt == null || txt.trim().isEmpty()) {
            return false;
        }
        Message msg = findMessageById(id);
        if (msg == null || !checkEditPerm(u, msg)) {
            return false;
        }
        msg.update(txt);
        return true;
    }

    /**
     * Soft-deletes a message if it exists and subclass-defined checkDeletePerm(u, msg) passes.
     */
    @Override
    public boolean delete(User u, String id) {
        Message msg = findMessageById(id);
        if (msg == null || !checkDeletePerm(u, msg)) {
            return false;
        }
        msg.markDeleted();
        return true;
    }

    /**
     * Returns the chat history for a member and updates their last read timestamp.
     */
    @Override
    public List<Message> viewHistory(User u) {
        if (!isMember(u)) {
            throw new IllegalArgumentException("User " + (u == null ? "null" : u.getName())
                    + " is not a member of chat room " + chatId + ".");
        }
        LocalDateTime readTime = LocalDateTime.now();
        if (!messages.isEmpty()) {
            LocalDateTime latestMsgTime = messages.get(messages.size() - 1).getTimestamp();
            if (latestMsgTime.isAfter(readTime)) {
                readTime = latestMsgTime;
            }
        }
        u.markAsRead(chatId, readTime);
        return Collections.unmodifiableList(new ArrayList<>(messages));
    }

    /**
     * Counts messages sent by other users strictly after the user's last read timestamp.
     */
    public int getUnreadCount(User u) {
        if (!isMember(u)) {
            return 0;
        }
        LocalDateTime lastRead = u.getLastReadTime(chatId);
        int count = 0;
        for (Message msg : messages) {
            if (msg.getSender().equals(u)) {
                continue;
            }
            if (lastRead == null || msg.getTimestamp().isAfter(lastRead)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Edit guard: only the original sender (who is still a member) can edit a non-deleted message.
     */
    protected boolean checkEditPerm(User u, Message msg) {
        return u != null
                && msg != null
                && isMember(u)
                && !msg.isDeleted()
                && msg.getSender().equals(u);
    }

    /**
     * Abstract delete guard overridden by subclasses (PrivateChat vs. GroupChat).
     */
    protected abstract boolean checkDeletePerm(User u, Message msg);

    // --- Helpful extension methods for CLI & Web UI ---

    public boolean canEdit(User u, Message msg) {
        return checkEditPerm(u, msg);
    }

    public boolean canDelete(User u, Message msg) {
        return checkDeletePerm(u, msg);
    }

    public String getChatId() {
        return chatId;
    }

    public List<User> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public Message getLatestMessage() {
        if (messages.isEmpty()) {
            return null;
        }
        return messages.get(messages.size() - 1);
    }

    public boolean isMember(User u) {
        return u != null && members.contains(u);
    }

    public Message findMessageById(String id) {
        if (id == null) {
            return null;
        }
        for (Message msg : messages) {
            if (msg.getMsgId().equalsIgnoreCase(id.trim())) {
                return msg;
            }
        }
        return null;
    }

    /**
     * Searches non-deleted messages containing the keyword (case-insensitive).
     */
    public List<Message> searchMessages(User u, String keyword) {
        if (!isMember(u)) {
            throw new IllegalArgumentException("Only room members can search messages.");
        }
        List<Message> matches = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return matches;
        }
        String needle = keyword.trim().toLowerCase();
        for (Message msg : messages) {
            if (!msg.isDeleted() && msg.getContent().toLowerCase().contains(needle)) {
                matches.add(msg);
            }
        }
        return matches;
    }

    public abstract String getRoomType();

    public abstract String getDisplayName(User viewer);

    /**
     * Ensures timestamps remain strictly monotonic even when multiple messages
     * are sent within the same millisecond.
     */
    private LocalDateTime nextMonotonicTimestamp() {
        LocalDateTime now = LocalDateTime.now();
        if (!messages.isEmpty()) {
            LocalDateTime last = messages.get(messages.size() - 1).getTimestamp();
            if (!now.isAfter(last)) {
                return last.plusNanos(1_000);
            }
        }
        return now;
    }
}
