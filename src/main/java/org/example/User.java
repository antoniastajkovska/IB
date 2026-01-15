package org.example;

public class User {
    private String username;
    private String email;
    private String hashedPassword;

    public User() {}

    public User(String username, String email, String hashedPassword) {
        this.username = username;
        this.email = email;
        this.hashedPassword = hashedPassword;
    }

    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getHashedPassword() { return hashedPassword; }

    public String toJson() {
        return String.format("{\"username\":\"%s\",\"email\":\"%s\",\"hashedPassword\":\"%s\"}",
                escapeJson(username), escapeJson(email), escapeJson(hashedPassword));
    }

    public static User fromJson(String json) {
        return new User(extractValue(json, "username"), extractValue(json, "email"), extractValue(json, "hashedPassword"));
    }

    private static String extractValue(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start == -1) return "";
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

    private String escapeJson(String value) { return escape(value); }
}

