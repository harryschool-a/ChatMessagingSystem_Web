package chat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * Built-in zero-dependency Java HTTP server for the OOP Group 8 Chat / Messaging System.
 * Serves a Messenger-like web UI and exposes REST endpoints backed directly by
 * ChatSystem, ChatRoom, PrivateChat, GroupChat, User, and Message.
 */
public class ChatWebServer {
    private static final int DEFAULT_PORT = 8080;
    private static final Object LOCK = new Object();
    private static final ChatSystem system = new ChatSystem();

    private static final Map<String, String> keys = new HashMap<>();
    private static long revision;

    private static String issueKey(User user) {
        String key = UUID.randomUUID().toString();
        keys.put(user.getUserId(), key);
        return key;
    }

    private static boolean authorized(HttpExchange ex, String id) throws IOException {
        String key = keys.get(id);
        if (key != null && ("Bearer " + key).equals(ex.getRequestHeaders().getFirst("Authorization"))) {
            return true;
        }
        sendJson(ex, 401, "{\"ok\":false,\"error\":\"Select a user and enter a valid access key.\"}");
        return false;
    }

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                port = DEFAULT_PORT;
            }
        }

        seedInitialData();

        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", ChatWebServer::handleIndex);
        server.createContext("/api/state", ChatWebServer::handleState);
        server.createContext("/api/users", ChatWebServer::handleRegisterUser);
        server.createContext("/api/rooms/private", ChatWebServer::handleCreatePrivate);
        server.createContext("/api/rooms/group", ChatWebServer::handleCreateGroup);
        server.createContext("/api/messages/send", ChatWebServer::handleSend);
        server.createContext("/api/messages/edit", ChatWebServer::handleEdit);
        server.createContext("/api/messages/delete", ChatWebServer::handleDelete);
        server.createContext("/api/messages/search", ChatWebServer::handleSearch);
        server.createContext("/api/rooms/add-member", ChatWebServer::handleAddMember);
        server.createContext("/api/rooms/remove-member", ChatWebServer::handleRemoveMember);
        server.createContext("/api/notifications/clear", ChatWebServer::handleClearNotifications);

        server.setExecutor(Executors.newFixedThreadPool(16));
        server.start();
        if (Arrays.asList(args).contains("--open")) {
            try {
                java.awt.Desktop.getDesktop().browse(java.net.URI.create("http://localhost:" + port));
            } catch (IOException | UnsupportedOperationException e) {
                System.out.println("Please open the local browser URL manually.");
            }
        }

        String lanIp = detectLanIp();
        System.out.println("==========================================================");
        System.out.println("  OOP Group 8 - Messenger Web Chat Server is RUNNING!     ");
        System.out.println("==========================================================");
        System.out.println("  Local browser : http://localhost:" + port);
        if (lanIp != null) {
            System.out.println("  Same Wi-Fi    : http://" + lanIp + ":" + port);
        }
        System.out.println("  Tip: Open 2 browser tabs (or another device on Wi-Fi)");
        System.out.println("       as Alice and Bob to test real-time online chat!");
        System.out.println("  Press Ctrl+C to stop the server.");
        System.out.println("==========================================================");
    }

    private static void seedInitialData() {
        synchronized (LOCK) {
            User alice = system.registerUser("Alice");
            User bob = system.registerUser("Bob");
            User charlie = system.registerUser("Charlie");

            for (User user : system.getAllUsers()) {
                System.out.println(user.getName() + " access key: " + issueKey(user));
            }

            PrivateChat dm = system.createPrivateChat(alice, bob);
            dm.send(bob, "Hey Alice! Ready for the OOP Group 8 live demo?");
            dm.send(alice, "Yes! Open another tab as Bob to test real-time chat.");

            GroupChat group = system.createGroupChat("OOP Group 8", alice, Arrays.asList(bob, charlie));
            group.send(alice, "Welcome to Group 8's Messenger web chat!");
            group.send(charlie, "Admin can delete any message here, while PrivateChat only allows the sender.");
        }
    }

    private static void handleIndex(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendText(ex, 405, "text/plain", "Method Not Allowed");
            return;
        }
        Path htmlPath = Paths.get("web", "index.html");
        if (!Files.exists(htmlPath)) {
            sendText(ex, 404, "text/plain; charset=utf-8",
                    "Missing web/index.html. Please run from the project root directory.");
            return;
        }
        byte[] bytes = Files.readAllBytes(htmlPath);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void handleState(HttpExchange ex) throws IOException {
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        String userId = q.get("userId");
        String activeRoomId = q.get("activeRoomId");

        synchronized (LOCK) {
            if (userId != null && !authorized(ex, userId)) return;
            User current = system.getUserById(userId);
            String tag = "\"" + revision + ":" + userId + ":" +
                    (activeRoomId == null ? "" : java.net.URLEncoder.encode(activeRoomId, StandardCharsets.UTF_8)) + "\"";
            ex.getResponseHeaders().set("ETag", tag);
            if (tag.equals(ex.getRequestHeaders().getFirst("If-None-Match"))) {
                ex.sendResponseHeaders(304, -1);
                ex.close();
                return;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("{");

            // All users
            sb.append("\"users\":[");
            boolean firstU = true;
            for (User u : system.getAllUsers()) {
                if (!firstU) sb.append(",");
                firstU = false;
                sb.append("{")
                        .append("\"userId\":").append(js(u.getUserId())).append(",")
                        .append("\"name\":").append(js(u.getName())).append(",")
                        .append("\"totalUnread\":").append(u == current ? system.getTotalUnreadCount(u) : 0)
                        .append("}");
            }
            sb.append("],");

            // Current user
            if (current != null) {
                sb.append("\"currentUser\":{")
                        .append("\"userId\":").append(js(current.getUserId())).append(",")
                        .append("\"name\":").append(js(current.getName())).append(",")
                        .append("\"notifications\":[");
                List<String> notices = current.getNotifications();
                for (int i = 0; i < notices.size(); i++) {
                    if (i > 0) sb.append(",");
                    sb.append(js(notices.get(i)));
                }
                sb.append("]},");
            } else {
                sb.append("\"currentUser\":null,");
            }

            // Active room messages first (if open, calling viewHistory updates lastReadMap!)
            ChatRoom activeRoom = null;
            List<Message> activeHistory = null;
            if (current != null && activeRoomId != null && !activeRoomId.isEmpty()) {
                ChatRoom candidate = system.getRoomById(activeRoomId);
                if (candidate != null && candidate.isMember(current)) {
                    activeRoom = candidate;
                    if (activeRoom.getUnreadCount(current) > 0) revision++;
                    activeHistory = activeRoom.viewHistory(current);
                }
            }

            // User's rooms
            sb.append("\"rooms\":[");
            if (current != null) {
                List<ChatRoom> myRooms = system.getRoomsForUser(current);
                for (int i = 0; i < myRooms.size(); i++) {
                    if (i > 0) sb.append(",");
                    ChatRoom r = myRooms.get(i);
                    Message latest = r.getLatestMessage();
                    String preview = (latest == null)
                            ? "No messages yet"
                            : latest.getSender().getName() + ": " + latest.getDisplayContent();
                    String adminId = (r instanceof GroupChat) ? ((GroupChat) r).getAdmin().getUserId() : "";
                    String adminName = (r instanceof GroupChat) ? ((GroupChat) r).getAdmin().getName() : "";
                    String groupName = (r instanceof GroupChat) ? ((GroupChat) r).getGroupName() : "";

                    sb.append("{")
                            .append("\"chatId\":").append(js(r.getChatId())).append(",")
                            .append("\"roomType\":").append(js(r.getRoomType())).append(",")
                            .append("\"displayName\":").append(js(r.getDisplayName(current))).append(",")
                            .append("\"groupName\":").append(js(groupName)).append(",")
                            .append("\"adminId\":").append(js(adminId)).append(",")
                            .append("\"adminName\":").append(js(adminName)).append(",")
                            .append("\"unreadCount\":").append(r.getUnreadCount(current)).append(",")
                            .append("\"preview\":").append(js(preview)).append(",")
                            .append("\"members\":[");
                    List<User> mems = r.getMembers();
                    for (int m = 0; m < mems.size(); m++) {
                        if (m > 0) sb.append(",");
                        sb.append("{\"userId\":").append(js(mems.get(m).getUserId()))
                                .append(",\"name\":").append(js(mems.get(m).getName())).append("}");
                    }
                    sb.append("]}");
                }
            }
            sb.append("],");

            // Active room details & messages
            if (activeRoom != null && activeHistory != null) {
                sb.append("\"activeRoom\":{")
                        .append("\"chatId\":").append(js(activeRoom.getChatId())).append(",")
                        .append("\"roomType\":").append(js(activeRoom.getRoomType())).append(",")
                        .append("\"displayName\":").append(js(activeRoom.getDisplayName(current))).append(",")
                        .append("\"messages\":[");
                for (int i = 0; i < activeHistory.size(); i++) {
                    if (i > 0) sb.append(",");
                    appendMessageJson(sb, activeRoom, current, activeHistory.get(i));
                }
                sb.append("]}");
            } else {
                sb.append("\"activeRoom\":null");
            }

            sb.append("}");
            sendJson(ex, 200, sb.toString());
        }
    }

    private static void handleRegisterUser(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        String name = body.get("name");
        synchronized (LOCK) {
            try {
                User u = system.registerUser(name);
                sendChange(ex, "{\"ok\":true,\"userId\":" + js(u.getUserId())
                        + ",\"key\":" + js(issueKey(u))
                        + ",\"name\":" + js(u.getName()) + "}");
            } catch (IllegalArgumentException e) {
                sendJson(ex, 400, "{\"ok\":false,\"error\":" + js(e.getMessage()) + "}");
            }
        }
    }

    private static void handleCreatePrivate(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            User u1 = system.getUserById(body.get("userId"));
            User u2 = system.getUserById(body.get("otherUserId"));
            try {
                PrivateChat chat = system.createPrivateChat(u1, u2);
                sendChange(ex, "{\"ok\":true,\"chatId\":" + js(chat.getChatId()) + "}");
            } catch (IllegalArgumentException e) {
                sendJson(ex, 400, "{\"ok\":false,\"error\":" + js(e.getMessage()) + "}");
            }
        }
    }

    private static void handleCreateGroup(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            User admin = system.getUserById(body.get("userId"));
            String groupName = body.get("groupName");
            String rawMembers = body.getOrDefault("memberIds", "");
            List<User> members = new ArrayList<>();
            for (String token : rawMembers.split(",")) {
                User u = system.getUserById(token.trim());
                if (u != null) {
                    members.add(u);
                }
            }
            try {
                GroupChat group = system.createGroupChat(groupName, admin, members);
                sendChange(ex, "{\"ok\":true,\"chatId\":" + js(group.getChatId()) + "}");
            } catch (IllegalArgumentException e) {
                sendJson(ex, 400, "{\"ok\":false,\"error\":" + js(e.getMessage()) + "}");
            }
        }
    }

    private static void handleSend(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            User u = system.getUserById(body.get("userId"));
            ChatRoom room = system.getRoomById(body.get("chatId"));
            if (u == null || room == null) {
                sendJson(ex, 404, "{\"ok\":false,\"error\":\"User or room not found.\"}");
                return;
            }
            try {
                room.send(u, body.get("text"));
                sendChange(ex, "{\"ok\":true}");
            } catch (IllegalArgumentException e) {
                sendJson(ex, 400, "{\"ok\":false,\"error\":" + js(e.getMessage()) + "}");
            }
        }
    }

    private static void handleEdit(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            User u = system.getUserById(body.get("userId"));
            ChatRoom room = system.getRoomById(body.get("chatId"));
            if (u == null || room == null) {
                sendJson(ex, 404, "{\"ok\":false,\"error\":\"User or room not found.\"}");
                return;
            }
            boolean ok = room.edit(u, body.get("msgId"), body.get("text"));
            if (ok) {
                sendChange(ex, "{\"ok\":true}");
            } else {
                sendJson(ex, 403, "{\"ok\":false,\"error\":\"Edit denied (only the sender can edit a non-deleted message).\"}");
            }
        }
    }

    private static void handleDelete(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            User u = system.getUserById(body.get("userId"));
            ChatRoom room = system.getRoomById(body.get("chatId"));
            if (u == null || room == null) {
                sendJson(ex, 404, "{\"ok\":false,\"error\":\"User or room not found.\"}");
                return;
            }
            boolean ok = room.delete(u, body.get("msgId"));
            if (ok) {
                sendChange(ex, "{\"ok\":true}");
            } else {
                sendJson(ex, 403, "{\"ok\":false,\"error\":\"Delete denied by checkDeletePerm().\"}");
            }
        }
    }

    private static void handleSearch(HttpExchange ex) throws IOException {
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        synchronized (LOCK) {
            if (!authorized(ex, q.get("userId"))) return;
            User u = system.getUserById(q.get("userId"));
            ChatRoom room = system.getRoomById(q.get("chatId"));
            if (u == null || room == null || !room.isMember(u)) {
                sendJson(ex, 404, "{\"ok\":false,\"results\":[]}");
                return;
            }
            List<Message> results = room.searchMessages(u, q.get("q"));
            StringBuilder sb = new StringBuilder("{\"ok\":true,\"results\":[");
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) sb.append(",");
                appendMessageJson(sb, room, u, results.get(i));
            }
            sb.append("]}");
            sendJson(ex, 200, sb.toString());
        }
    }

    private static void handleAddMember(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            ChatRoom room = system.getRoomById(body.get("chatId"));
            User target = system.getUserById(body.get("targetUserId"));
            if (room == null || target == null) {
                sendJson(ex, 404, "{\"ok\":false,\"error\":\"Room or user not found.\"}");
                return;
            }
            if (!room.isMember(system.getUserById(body.get("userId")))) {
                sendJson(ex, 403, "{\"ok\":false,\"error\":\"Only members may invite users.\"}");
                return;
            }
            boolean ok = room.addMember(target);
            if (ok) {
                sendChange(ex, "{\"ok\":true}");
            } else {
                String reason = (room instanceof PrivateChat)
                        ? "PrivateChat is fixed at 2 users (addMember() returns false)."
                        : "User is already a member of this group.";
                sendJson(ex, 400, "{\"ok\":false,\"error\":" + js(reason) + "}");
            }
        }
    }

    private static void handleRemoveMember(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            ChatRoom room = system.getRoomById(body.get("chatId"));
            User caller = system.getUserById(body.get("userId"));
            User target = system.getUserById(body.get("targetUserId"));
            if (!(room instanceof GroupChat)) {
                sendJson(ex, 400, "{\"ok\":false,\"error\":\"Remove member is only supported in GroupChat.\"}");
                return;
            }
            boolean ok = ((GroupChat) room).removeMember(caller, target);
            if (ok) {
                sendChange(ex, "{\"ok\":true}");
            } else {
                sendJson(ex, 403, "{\"ok\":false,\"error\":\"Only the GroupChat admin can remove other members.\"}");
            }
        }
    }

    private static void handleClearNotifications(HttpExchange ex) throws IOException {
        Map<String, String> body = parseFormBody(ex);
        synchronized (LOCK) {
            if (!authorized(ex, body.get("userId"))) return;
            User u = system.getUserById(body.get("userId"));
            if (u != null) {
                u.clearNotifications();
            }
            sendChange(ex, "{\"ok\":true}");
        }
    }

    private static void appendMessageJson(StringBuilder sb, ChatRoom room, User viewer, Message m) {
        sb.append("{")
                .append("\"msgId\":").append(js(m.getMsgId())).append(",")
                .append("\"senderId\":").append(js(m.getSender().getUserId())).append(",")
                .append("\"senderName\":").append(js(m.getSender().getName())).append(",")
                .append("\"content\":").append(js(m.isDeleted() ? "" : m.getContent())).append(",")
                .append("\"displayContent\":").append(js(m.getDisplayContent())).append(",")
                .append("\"timestamp\":").append(js(m.getFormattedTimestamp())).append(",")
                .append("\"isEdited\":").append(m.isEdited()).append(",")
                .append("\"isDeleted\":").append(m.isDeleted()).append(",")
                .append("\"canEdit\":").append(room.canEdit(viewer, m)).append(",")
                .append("\"canDelete\":").append(room.canDelete(viewer, m))
                .append("}");
    }

    private static Map<String, String> parseFormBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return parseQuery(raw);
        }
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void sendChange(HttpExchange ex, String json) throws IOException {
        revision++;
        sendJson(ex, 200, json);
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendText(ex, status, "application/json; charset=utf-8", json);
    }

    private static void sendText(HttpExchange ex, int status, String contentType, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String js(String s) {
        if (s == null) {
            return "\"\"";
        }
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\b': out.append("\\b"); break;
                case '\f': out.append("\\f"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        out.append("\"");
        return out.toString();
    }

    private static String detectLanIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
            // Fallback to null if network inspection is unavailable
        }
        return null;
    }
}
