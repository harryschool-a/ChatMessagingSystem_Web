package chat;

import java.util.List;

/**
 * Represents a multi-user group chat room (2 or more users) with an assigned admin.
 * Supports adding new members, admin-only member removal, and sender-or-admin message deletion.
 */
public class GroupChat extends ChatRoom {
    private String groupName;
    private User admin;

    public GroupChat(String chatId, String groupName, User admin, List<User> initialMembers) {
        super(chatId);
        if (groupName == null || groupName.trim().isEmpty()) {
            throw new IllegalArgumentException("Group name cannot be empty.");
        }
        if (admin == null) {
            throw new IllegalArgumentException("GroupChat requires an admin.");
        }
        this.groupName = groupName.trim();
        this.admin = admin;
        this.members.add(admin);

        if (initialMembers != null) {
            for (User u : initialMembers) {
                if (u != null && !this.members.contains(u)) {
                    this.members.add(u);
                }
            }
        }
        if (this.members.size() < 2) {
            throw new IllegalArgumentException("GroupChat requires at least 2 distinct users.");
        }
    }

    /**
     * Removes a member from the group. Only the current admin can remove another member.
     * The admin cannot remove themselves directly (transfer admin first).
     */
    public boolean removeMember(User admin, User user) {
        if (admin == null || user == null) {
            return false;
        }
        if (!this.admin.equals(admin)) {
            return false;
        }
        if (user.equals(this.admin)) {
            return false;
        }
        return members.remove(user);
    }

    /**
     * Delete guard for GroupChat: either the original sender or the group admin
     * can delete a non-deleted message.
     */
    @Override
    protected boolean checkDeletePerm(User u, Message msg) {
        if (u == null || msg == null || !isMember(u) || msg.isDeleted()) {
            return false;
        }
        return msg.getSender().equals(u) || u.equals(admin);
    }

    // --- Extension helpers ---

    public String getGroupName() {
        return groupName;
    }

    public User getAdmin() {
        return admin;
    }

    public boolean renameGroup(User caller, String newName) {
        if (caller == null || !caller.equals(admin) || newName == null || newName.trim().isEmpty()) {
            return false;
        }
        this.groupName = newName.trim();
        return true;
    }

    public boolean transferAdmin(User caller, User newAdmin) {
        if (caller == null || !caller.equals(admin) || newAdmin == null || !isMember(newAdmin)) {
            return false;
        }
        this.admin = newAdmin;
        return true;
    }

    @Override
    public String getRoomType() {
        return "GroupChat";
    }

    @Override
    public String getDisplayName(User viewer) {
        return "Group: " + groupName + " (Admin: " + admin.getName() + ")";
    }
}
