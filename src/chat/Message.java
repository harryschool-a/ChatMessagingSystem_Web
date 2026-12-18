package chat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Represents a single chat message owned by a ChatRoom (Composition)
 * and associated with its sender User (Association).
 * Private fields are modified strictly through update() and markDeleted() (Encapsulation).
 */
public class Message {
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String msgId;
    private final User sender;
    private String content;
    private final LocalDateTime timestamp;
    private boolean isEdited;
    private boolean isDeleted;

    public Message(String msgId, User sender, String content) {
        this(msgId, sender, content, LocalDateTime.now());
    }

    public Message(String msgId, User sender, String content, LocalDateTime timestamp) {
        if (msgId == null || msgId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be empty.");
        }
        if (sender == null) {
            throw new IllegalArgumentException("Sender cannot be null.");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty.");
        }
        this.msgId = msgId;
        this.sender = sender;
        this.content = content.trim();
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
        this.isEdited = false;
        this.isDeleted = false;
    }

    /**
     * Updates the message text and marks it as edited.
     */
    public void update(String txt) {
        if (this.isDeleted) {
            throw new IllegalStateException("Cannot edit a deleted message.");
        }
        if (txt == null || txt.trim().isEmpty()) {
            throw new IllegalArgumentException("Updated message content cannot be empty.");
        }
        this.content = txt.trim();
        this.isEdited = true;
    }

    /**
     * Performs a soft delete so history preserves the record without revealing original text.
     */
    public void markDeleted() {
        this.isDeleted = true;
    }

    /**
     * Returns the display string for chat history according to soft-delete and edit state.
     */
    public String getDisplayContent() {
        if (isDeleted) {
            return "[Message deleted]";
        }
        if (isEdited) {
            return content + " (edited)";
        }
        return content;
    }

    public String getMsgId() {
        return msgId;
    }

    public User getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isEdited() {
        return isEdited;
    }

    public boolean isDeleted() {
        return isDeleted;
    }

    public String getFormattedTimestamp() {
        return timestamp.format(DISPLAY_FORMAT);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s): %s",
                msgId, sender.getName(), getFormattedTimestamp(), getDisplayContent());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Message)) {
            return false;
        }
        Message other = (Message) o;
        return Objects.equals(msgId, other.msgId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(msgId);
    }
}
