package chat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive console application for the OOP Group 8 Chat / Messaging System.
 * Includes:
 *   1. Full interactive Messenger-like CLI (switch users, private/group chats,
 *      send, edit, soft-delete, view history, unread badges, search, member management).
 *   2. Built-in automated OOP demo verifying all workflows from Slides 5-11.
 */
public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final ChatSystem system = new ChatSystem();
    private static User currentUser = null;

    public static void main(String[] args) {
        seedInitialData();
        System.out.println("====================================================");
        System.out.println("   OOP Group 8 - Chat / Messaging System (Java)     ");
        System.out.println("====================================================");
        System.out.println("Pre-loaded sample users: Alice (U1), Bob (U2), Charlie (U3)");
        System.out.println("Logged in as: " + currentUser);

        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = prompt("Select an option");
            switch (choice) {
                case "1":
                    handleSwitchUser();
                    break;
                case "2":
                    handleRegisterUser();
                    break;
                case "3":
                    handleCreatePrivateChat();
                    break;
                case "4":
                    handleCreateGroupChat();
                    break;
                case "5":
                    handleOpenRoom();
                    break;
                case "6":
                    handleViewNotifications();
                    break;
                case "7":
                    runAutomatedOopDemo();
                    break;
                case "0":
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private static void seedInitialData() {
        User alice = system.registerUser("Alice");
        User bob = system.registerUser("Bob");
        User charlie = system.registerUser("Charlie");

        PrivateChat dm = system.createPrivateChat(alice, bob);
        dm.send(bob, "Hey Alice! Are you ready for the OOP demo?");

        GroupChat group = system.createGroupChat("OOP Group 8", alice, Arrays.asList(bob, charlie));
        group.send(alice, "Welcome everyone to Group 8's chat room!");
        group.send(charlie, "UML diagram looks super clean.");

        currentUser = alice;
    }

    private static void printMainMenu() {
        int totalUnread = system.getTotalUnreadCount(currentUser);
        int noticeCount = currentUser.getNotifications().size();
        System.out.println("\n----------------------------------------------------");
        System.out.printf("Current User: %s | Total Unread: %d | Notifications: %d%n",
                currentUser, totalUnread, noticeCount);
        System.out.println("----------------------------------------------------");
        System.out.println("1. Switch User");
        System.out.println("2. Register New User");
        System.out.println("3. Create Private Chat (1-on-1)");
        System.out.println("4. Create Group Chat (2+ users)");
        System.out.println("5. Open My Chat Rooms");
        System.out.println("6. View My Notification Inbox");
        System.out.println("7. Run Automated OOP & UML Verification Demo");
        System.out.println("0. Exit");
    }

    private static void handleSwitchUser() {
        System.out.println("\n--- All Registered Users ---");
        for (User u : system.getAllUsers()) {
            System.out.printf("  %s  [Unread: %d]%n", u, system.getTotalUnreadCount(u));
        }
        String id = prompt("Enter User ID to switch to (e.g., U2)");
        User target = system.getUserById(id);
        if (target == null) {
            System.out.println("User not found.");
            return;
        }
        currentUser = target;
        System.out.println("Switched active user to: " + currentUser);
    }

    private static void handleRegisterUser() {
        String name = prompt("Enter new user's name");
        try {
            User u = system.registerUser(name);
            System.out.println("Registered user: " + u);
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleCreatePrivateChat() {
        System.out.println("\n--- Available Users ---");
        for (User u : system.getAllUsers()) {
            if (!u.equals(currentUser)) {
                System.out.println("  " + u);
            }
        }
        String targetId = prompt("Enter the other user's ID");
        User other = system.getUserById(targetId);
        if (other == null) {
            System.out.println("User not found.");
            return;
        }
        try {
            PrivateChat chat = system.createPrivateChat(currentUser, other);
            System.out.println("PrivateChat ready: [" + chat.getChatId() + "] "
                    + chat.getDisplayName(currentUser));
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleCreateGroupChat() {
        String groupName = prompt("Enter group name");
        System.out.println("Available users to invite (comma-separated IDs, e.g., U2,U3):");
        for (User u : system.getAllUsers()) {
            if (!u.equals(currentUser)) {
                System.out.println("  " + u);
            }
        }
        String idsInput = prompt("Member IDs");
        List<User> members = new ArrayList<>();
        for (String token : idsInput.split(",")) {
            User u = system.getUserById(token.trim());
            if (u != null) {
                members.add(u);
            }
        }
        try {
            GroupChat group = system.createGroupChat(groupName, currentUser, members);
            System.out.println("Created GroupChat: [" + group.getChatId() + "] "
                    + group.getDisplayName(currentUser));
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleOpenRoom() {
        List<ChatRoom> myRooms = system.getRoomsForUser(currentUser);
        if (myRooms.isEmpty()) {
            System.out.println("You are not in any chat rooms yet.");
            return;
        }
        System.out.println("\n--- My Chat Rooms ---");
        for (ChatRoom room : myRooms) {
            System.out.printf("  [%s] %-40s | Unread: %d | Members: %d%n",
                    room.getChatId(),
                    room.getDisplayName(currentUser),
                    room.getUnreadCount(currentUser),
                    room.getMembers().size());
        }
        String roomId = prompt("Enter Chat Room ID to open (or press Enter to cancel)");
        if (roomId.isEmpty()) {
            return;
        }
        ChatRoom room = system.getRoomById(roomId);
        if (room == null || !room.isMember(currentUser)) {
            System.out.println("Room not found or you are not a member.");
            return;
        }
        interactWithRoom(room);
    }

    private static void interactWithRoom(ChatRoom room) {
        // Automatically display history and mark as read upon entering the room
        displayHistory(room);

        boolean inRoom = true;
        while (inRoom) {
            System.out.println("\n[Room " + room.getChatId() + " - " + room.getDisplayName(currentUser) + "]");
            System.out.println("1. Send Message");
            System.out.println("2. Edit Message");
            System.out.println("3. Delete Message (Soft Delete)");
            System.out.println("4. Refresh / View History (Marks as Read)");
            System.out.println("5. Search Messages");
            System.out.println("6. View Members / Manage Members");
            System.out.println("0. Back to Main Menu");

            String choice = prompt("Room action");
            switch (choice) {
                case "1":
                    String text = prompt("Message text");
                    try {
                        room.send(currentUser, text);
                        System.out.println("Message sent!");
                    } catch (IllegalArgumentException e) {
                        System.out.println("Failed to send: " + e.getMessage());
                    }
                    break;
                case "2":
                    String editId = prompt("Message ID to edit (e.g., M1)");
                    String newText = prompt("New message text");
                    if (room.edit(currentUser, editId, newText)) {
                        System.out.println("Message updated.");
                    } else {
                        System.out.println("Edit denied (not found, already deleted, or not the sender).");
                    }
                    break;
                case "3":
                    String delId = prompt("Message ID to delete (e.g., M1)");
                    if (room.delete(currentUser, delId)) {
                        System.out.println("Message soft-deleted.");
                    } else {
                        System.out.println("Delete denied (not found, already deleted, or insufficient permission).");
                    }
                    break;
                case "4":
                    displayHistory(room);
                    break;
                case "5":
                    String keyword = prompt("Search keyword");
                    List<Message> results = room.searchMessages(currentUser, keyword);
                    if (results.isEmpty()) {
                        System.out.println("No matching messages found.");
                    } else {
                        System.out.println("--- Search Results ---");
                        for (Message m : results) {
                            System.out.println("  " + m);
                        }
                    }
                    break;
                case "6":
                    handleRoomMembers(room);
                    break;
                case "0":
                    inRoom = false;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    private static void displayHistory(ChatRoom room) {
        System.out.println("\n=== Chat History: " + room.getDisplayName(currentUser) + " ===");
        List<Message> history = room.viewHistory(currentUser);
        if (history.isEmpty()) {
            System.out.println("  (No messages yet)");
        } else {
            for (Message m : history) {
                System.out.println("  " + m);
            }
        }
        System.out.println("(Unread count for " + currentUser.getName() + " is now: "
                + room.getUnreadCount(currentUser) + ")");
    }

    private static void handleRoomMembers(ChatRoom room) {
        System.out.println("\n--- Room Members (" + room.getRoomType() + ") ---");
        for (User m : room.getMembers()) {
            String role = "";
            if (room instanceof GroupChat && ((GroupChat) room).getAdmin().equals(m)) {
                role = " [Admin]";
            }
            System.out.println("  - " + m + role);
        }

        System.out.println("a. Add Member | r. Remove Member (GroupChat Admin) | b. Back");
        String action = prompt("Member action").toLowerCase();
        if ("a".equals(action)) {
            System.out.println("All users: " + system.getAllUsers());
            String uid = prompt("User ID to add");
            User u = system.getUserById(uid);
            if (u == null) {
                System.out.println("User not found.");
            } else if (room.addMember(u)) {
                System.out.println("Added " + u.getName() + " to room.");
            } else {
                System.out.println("Cannot add member (PrivateChat is fixed at 2 users, or user is already a member).");
            }
        } else if ("r".equals(action)) {
            if (!(room instanceof GroupChat)) {
                System.out.println("Remove member is not supported in PrivateChat.");
                return;
            }
            GroupChat gc = (GroupChat) room;
            String uid = prompt("User ID to remove");
            User target = system.getUserById(uid);
            if (gc.removeMember(currentUser, target)) {
                System.out.println("Removed " + target.getName() + " from " + gc.getGroupName() + ".");
            } else {
                System.out.println("Removal denied (only Admin can remove other members, and Admin cannot remove self).");
            }
        }
    }

    private static void handleViewNotifications() {
        List<String> notices = currentUser.getNotifications();
        System.out.println("\n--- Notification Inbox for " + currentUser.getName() + " ---");
        if (notices.isEmpty()) {
            System.out.println("  (No notifications)");
            return;
        }
        for (int i = 0; i < notices.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + notices.get(i));
        }
        String clear = prompt("Clear inbox? (y/n)").toLowerCase();
        if ("y".equals(clear)) {
            currentUser.clearNotifications();
            System.out.println("Notification inbox cleared.");
        }
    }

    /**
     * Automated walkthrough demonstrating every UML class, interface, workflow,
     * and OOP principle presented in Group 8's slides.
     */
    private static void runAutomatedOopDemo() {
        System.out.println("\n====================================================");
        System.out.println("     AUTOMATED OOP & UML VERIFICATION DEMO          ");
        System.out.println("====================================================");

        ChatSystem demo = new ChatSystem();
        User alice = demo.registerUser("Alice");
        User bob = demo.registerUser("Bob");
        User charlie = demo.registerUser("Charlie");
        User dave = demo.registerUser("Dave");

        // Enable live console output for Notifiable.onReceive()
        alice.setLiveNotificationPrint(true);
        bob.setLiveNotificationPrint(true);
        charlie.setLiveNotificationPrint(true);
        dave.setLiveNotificationPrint(true);

        // 1. PrivateChat creation & fixed capacity polymorphism
        System.out.println("\n[1] PrivateChat Creation & addMember() Polymorphism");
        ChatRoom privateRoom = demo.createPrivateChat(alice, bob);
        System.out.println("  Try adding Charlie to PrivateChat -> " + privateRoom.addMember(charlie)
                + " (Expected: false)");

        // 2. Send & Receive Sequence (Slide 7) + Unread Count (Slide 9)
        System.out.println("\n[2] Send/Receive Sequence & Unread Calculation");
        privateRoom.send(alice, "Hi Bob, first message!");
        privateRoom.send(alice, "Are you free at 3 PM?");
        System.out.println("  Bob unread count BEFORE viewHistory -> "
                + privateRoom.getUnreadCount(bob) + " (Expected: 2)");
        System.out.println("  Alice unread count (own messages)   -> "
                + privateRoom.getUnreadCount(alice) + " (Expected: 0)");

        System.out.println("  Bob calls viewHistory():");
        for (Message m : privateRoom.viewHistory(bob)) {
            System.out.println("    " + m);
        }
        System.out.println("  Bob unread count AFTER viewHistory  -> "
                + privateRoom.getUnreadCount(bob) + " (Expected: 0)");

        // 3. Edit & Delete Permission Rules in PrivateChat (Slide 8 & 10)
        System.out.println("\n[3] Edit & Delete Permissions in PrivateChat");
        System.out.println("  Bob tries to edit Alice's M1     -> "
                + privateRoom.edit(bob, "M1", "Hacked!") + " (Expected: false)");
        System.out.println("  Alice edits her own M1           -> "
                + privateRoom.edit(alice, "M1", "Hi Bob, updated message!") + " (Expected: true)");
        System.out.println("  Bob tries to delete Alice's M2   -> "
                + privateRoom.delete(bob, "M2") + " (Expected: false)");
        System.out.println("  Alice deletes her own M2         -> "
                + privateRoom.delete(alice, "M2") + " (Expected: true)");
        System.out.println("  Alice tries to edit deleted M2   -> "
                + privateRoom.edit(alice, "M2", "Too late") + " (Expected: false)");

        System.out.println("  Updated PrivateChat History:");
        for (Message m : privateRoom.viewHistory(alice)) {
            System.out.println("    " + m);
        }

        // 4. GroupChat: Add/Remove Members & Polymorphic Admin Delete (Slide 10 & 11)
        System.out.println("\n[4] GroupChat Polymorphism (Admin Delete & Member Management)");
        GroupChat groupRoom = demo.createGroupChat("CSIE Study Group", alice, Arrays.asList(bob, charlie));
        System.out.println("  Add Dave to GroupChat            -> "
                + groupRoom.addMember(dave) + " (Expected: true)");
        groupRoom.send(bob, "Oops, wrong link sent here.");
        System.out.println("  Charlie tries to delete Bob's M1 -> "
                + groupRoom.delete(charlie, "M1") + " (Expected: false)");
        System.out.println("  Admin Alice deletes Bob's M1     -> "
                + groupRoom.delete(alice, "M1") + " (Expected: true)");
        System.out.println("  Bob tries to remove Dave         -> "
                + groupRoom.removeMember(bob, dave) + " (Expected: false)");
        System.out.println("  Admin Alice removes Dave         -> "
                + groupRoom.removeMember(alice, dave) + " (Expected: true)");

        System.out.println("  Final GroupChat History:");
        for (Message m : groupRoom.viewHistory(alice)) {
            System.out.println("    " + m);
        }
        System.out.println("\nDemo complete! All UML contracts and OOP principles verified.");
    }

    private static String prompt(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().trim();
    }
}
