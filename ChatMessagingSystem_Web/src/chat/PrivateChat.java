package chat;

/**
 * Represents a 1-on-1 private chat room fixed at exactly 2 distinct users.
 * Overrides addMember() to disallow adding members after initialization,
 * and overrides checkDeletePerm() so only the message sender can delete.
 */
public class PrivateChat extends ChatRoom {

    public PrivateChat(String chatId, User user1, User user2) {
        super(chatId);
        if (user1 == null || user2 == null) {
            throw new IllegalArgumentException("PrivateChat requires 2 non-null users.");
        }
        if (user1.equals(user2)) {
            throw new IllegalArgumentException("PrivateChat requires 2 distinct users.");
        }
        this.members.add(user1);
        this.members.add(user2);
    }

    /**
     * PrivateChat is fixed at 2 users; adding members after initialization is not allowed.
     */
    @Override
    public boolean addMember(User u) {
        return false;
    }

    /**
     * Delete guard for PrivateChat: only the original sender can delete a non-deleted message.
     */
    @Override
    protected boolean checkDeletePerm(User u, Message msg) {
        return u != null
                && msg != null
                && isMember(u)
                && !msg.isDeleted()
                && msg.getSender().equals(u);
    }

    public boolean hasParticipants(User u1, User u2) {
        return u1 != null && u2 != null
                && members.contains(u1)
                && members.contains(u2)
                && !u1.equals(u2);
    }

    @Override
    public String getRoomType() {
        return "PrivateChat";
    }

    @Override
    public String getDisplayName(User viewer) {
        for (User member : members) {
            if (!member.equals(viewer)) {
                return "Private Chat with " + member.getName();
            }
        }
        return "Private Chat (" + chatId + ")";
    }
}
