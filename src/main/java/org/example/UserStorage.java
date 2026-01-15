package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class UserStorage {
    private static final String USERS_FILE = "data/users.json";

    public UserStorage() {
        try {
            Files.createDirectories(Paths.get("data"));
            if (!Files.exists(Paths.get(USERS_FILE))) {
                Files.writeString(Paths.get(USERS_FILE), "[]");
            }
        } catch (IOException e) {
            System.err.println("User storage init failed: " + e.getMessage());
        }
    }

    public boolean saveUser(User user) {
        try {
            List<User> users = loadAllUsers();
            if (users.stream().anyMatch(u -> u.getUsername().equals(user.getUsername()) || u.getEmail().equals(user.getEmail()))) {
                return false;
            }
            users.add(user);
            saveAllUsers(users);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public User findByUsername(String username) {
        try {
            return loadAllUsers().stream().filter(u -> u.getUsername().equals(username)).findFirst().orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    public User findByEmail(String email) {
        try {
            return loadAllUsers().stream().filter(u -> u.getEmail().equals(email)).findFirst().orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    private List<User> loadAllUsers() {
        try {
            String content = Files.readString(Paths.get(USERS_FILE)).trim();
            if (content.isEmpty() || content.equals("[]")) return new ArrayList<>();
            content = content.substring(1, content.length() - 1).trim();
            if (content.isEmpty()) return new ArrayList<>();
            List<User> users = new ArrayList<>();
            int bc = 0, start = -1;
            for (int i = 0; i < content.length(); i++) {
                char c = content.charAt(i);
                if (c == '{') {
                    if (bc == 0) start = i;
                    bc++;
                } else if (c == '}') {
                    bc--;
                    if (bc == 0 && start != -1) {
                        users.add(User.fromJson(content.substring(start, i + 1)));
                        start = -1;
                    }
                }
            }
            return users;
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    private void saveAllUsers(List<User> users) {
        try {
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < users.size(); i++) {
                if (i > 0) json.append(",");
                json.append(users.get(i).toJson());
            }
            json.append("]");
            Files.writeString(Paths.get(USERS_FILE), json.toString());
        } catch (IOException e) {
            System.err.println("Failed to save users: " + e.getMessage());
        }
    }
}
