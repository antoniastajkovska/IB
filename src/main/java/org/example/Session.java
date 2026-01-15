package org.example;

import java.time.LocalDateTime;

public class Session {
    private String token;
    private String username;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    public Session() {}

    public Session(String token, String username, LocalDateTime expiresAt) {
        this.token = token;
        this.username = username;
        this.expiresAt = expiresAt;
        this.createdAt = LocalDateTime.now();
    }

    public String getToken() {
        return token; }

    public String getUsername() {
        return username;
    }
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public String toJson() {
        return String.format("{\"token\":\"%s\",\"username\":\"%s\",\"expiresAt\":\"%s\",\"createdAt\":\"%s\"}",
                escape(token), escape(username), expiresAt, createdAt != null ? createdAt : LocalDateTime.now());
    }

    public static Session fromJson(String json) {
        String token = extractValue(json, "token");
        String username = extractValue(json, "username");
        String expiresStr = extractValue(json, "expiresAt");
        String createdStr = extractValue(json, "createdAt");
        Session s = new Session(token, username, expiresStr.isEmpty() ? null : LocalDateTime.parse(expiresStr));
        s.createdAt = createdStr.isEmpty() ? LocalDateTime.now() : LocalDateTime.parse(createdStr);
        return s;
    }

    private static String extractValue(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start == -1)
            return "";
        start += search.length();
        int end = start;
        while (end < json.length() && (json.charAt(end) != '"' || (end > start && json.charAt(end - 1) == '\\'))) {
            end += json.charAt(end) == '\\' && end + 1 < json.length() ? 2 : 1;
        }
        return end >= json.length() ? "" : unescape(json.substring(start, end));
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private static String unescape(String s) {
        return s == null || s.isEmpty() ? s : s.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t");
    }
}