package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private static final String SESSIONS_FILE = "data/sessions.json";
    private final ConcurrentHashMap<String, Session> cache = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public SessionManager() {
        try {
            Files.createDirectories(Paths.get("data"));
            if (!Files.exists(Paths.get(SESSIONS_FILE))) {
                Files.writeString(Paths.get(SESSIONS_FILE), "[]");
            }
            loadSessions();
        } catch (IOException e) {
            System.err.println("Session init failed: " + e.getMessage());
        }
    }

    public String createSession(String username) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Session s = new Session(token, username, LocalDateTime.now().plusHours(24));
        cache.put(token, s);
        saveSessions();
        return token;
    }

    public Session getSession(String token) {
        if (token == null || token.isEmpty()) return null;
        Session s = cache.get(token);
        if (s == null || s.isExpired()) {
            if (s != null) {
                cache.remove(token);
                saveSessions();
            }
            return null;
        }
        return s;
    }

    public void deleteSession(String token) {
        if (token == null || token.isEmpty()) return;
        cache.remove(token);
        saveSessions();
    }

    private void loadSessions() {
        try {
            String content = Files.readString(Paths.get(SESSIONS_FILE)).trim();
            if (content.isEmpty() || content.equals("[]")) return;
            content = content.substring(1, content.length() - 1).trim();
            if (content.isEmpty()) return;
            int bc = 0, start = -1;
            for (int i = 0; i < content.length(); i++) {
                char c = content.charAt(i);
                if (c == '{') {
                    if (bc == 0) start = i;
                    bc++;
                } else if (c == '}') {
                    bc--;
                    if (bc == 0 && start != -1) {
                        try {
                            Session s = Session.fromJson(content.substring(start, i + 1));
                            if (!s.isExpired()) cache.put(s.getToken(), s);
                        } catch (Exception e) {}
                        start = -1;
                    }
                }
            }
        } catch (IOException e) {}
    }

    private void saveSessions() {
        try {
            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            for (Session s : cache.values()) {
                if (!first) json.append(",");
                json.append(s.toJson());
                first = false;
            }
            json.append("]");
            Files.writeString(Paths.get(SESSIONS_FILE), json.toString());
        } catch (IOException e) {}
    }
}
