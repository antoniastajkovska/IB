package org.example;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class AuthServer {
    private static final int PORT = 8082;
    private final UserStorage userStorage = new UserStorage();
    private final SessionManager sessionManager = new SessionManager();
    private final HttpServer server;

    public AuthServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/register", this::handleRegister);
        server.createContext("/api/login", this::handleLogin);
        server.createContext("/api/logout", this::handleLogout);
        server.createContext("/api/verify", this::handleVerify);
        server.createContext("/", this::handleStaticFiles);
    }

    private void handleRegister(HttpExchange e) throws IOException {
        if (!checkMethod(e, "POST"))
            return;
        Map<String, String> d = parseJson(new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String u = d.get("username"), em = d.get("email"), p = d.get("password");
        if (u == null || u.trim().isEmpty() || em == null || em.trim().isEmpty() || p == null || p.length() < 6) {
            sendError(e, 400, "Invalid input");
            return;
        }
        u = u.trim();
        em = em.trim().toLowerCase();
        if (!em.matches("^[A-Za-z0-9+_.-]+@.+$") || userStorage.findByUsername(u) != null || userStorage.findByEmail(em) != null) {
            sendError(e, 400, "Invalid email or user exists");
            return;
        }
        if (userStorage.saveUser(new User(u, em, PasswordUtil.hashPassword(p)))) {
            sendResponse(e, 201, "{\"success\":true,\"message\":\"Registered\"}");
        } else {
            sendError(e, 500, "Registration failed");
        }
    }

    private void handleLogin(HttpExchange e) throws IOException {
        if (!checkMethod(e, "POST"))
            return;
        Map<String, String> d = parseJson(new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String u = d.get("username"), p = d.get("password");
        if (u == null || u.trim().isEmpty() || p == null || p.isEmpty()) {
            sendError(e, 400, "Username and password required");
            return;
        }
        User user = userStorage.findByUsername(u.trim());
        if (user == null || !PasswordUtil.verifyPassword(p, user.getHashedPassword())) {
            sendError(e, 401, "Invalid credentials");
            return;
        }
        e.getResponseHeaders().add("Set-Cookie", "sessionToken=" + sessionManager.createSession(user.getUsername()) + "; Path=/; Max-Age=86400; HttpOnly");
        sendResponse(e, 200, String.format("{\"success\":true,\"user\":{\"username\":\"%s\",\"email\":\"%s\"}}", user.getUsername(), user.getEmail()));
    }

    private void handleVerify(HttpExchange e) throws IOException {
        if (!checkMethod(e, "GET"))
            return;
        String token = getCookie(e);
        Session s = token != null ? sessionManager.getSession(token) : null;
        if (s == null) {
            sendError(e, 401, "Invalid session");
            return;
        }
        User user = userStorage.findByUsername(s.getUsername());
        if (user == null) {
            sendError(e, 401, "User not found");
            return;
        }
        sendResponse(e, 200, String.format("{\"success\":true,\"user\":{\"username\":\"%s\",\"email\":\"%s\"}}", user.getUsername(), user.getEmail()));
    }

    private void handleLogout(HttpExchange e) throws IOException {
        if (!checkMethod(e, "POST"))
            return;
        String token = getCookie(e);
        if (token != null)
            sessionManager.deleteSession(token);
        e.getResponseHeaders().add("Set-Cookie", "sessionToken=; Path=/; Max-Age=0");
        sendResponse(e, 200, "{\"success\":true,\"message\":\"Logged out\"}");
    }

    private String getCookie(HttpExchange e) {
        String cookies = e.getRequestHeaders().getFirst("Cookie");
        if (cookies == null)
            return null;
        for (String c : cookies.split(";")) {
            String[] p = c.trim().split("=", 2);
            if (p.length == 2 && p[0].trim().equals("sessionToken"))
                return p[1].trim();
        }
        return null;
    }

    private void handleStaticFiles(HttpExchange e) throws IOException {
        String path = e.getRequestURI().getPath().equals("/") ? "/index.html" : e.getRequestURI().getPath();
        byte[] content = null;
        InputStream s = getClass().getClassLoader().getResourceAsStream("web" + path);
        if (s != null) {
            content = s.readAllBytes();
            s.close();
        } else {
            try {
                content = Files.readAllBytes(Paths.get("src/main/resources/web" + path));
            } catch (Exception ex) {}
        }
        if (content != null) {
            e.getResponseHeaders().set("Content-Type", path.endsWith(".html") ? "text/html" : path.endsWith(".css") ? "text/css" : path.endsWith(".js") ? "application/javascript" : "text/plain");
            e.sendResponseHeaders(200, content.length);
            e.getResponseBody().write(content);
        } else {
            byte[] nf = "<h1>404</h1>".getBytes();
            e.getResponseHeaders().set("Content-Type", "text/html");
            e.sendResponseHeaders(404, nf.length);
            e.getResponseBody().write(nf);
        }
        e.close();
    }

    private Map<String, String> parseJson(String json) {
        Map<String, String> m = new HashMap<>();
        json = json.trim().replace("{", "").replace("}", "");
        for (String pair : json.split(",")) {
            String[] kv = pair.split(":");
            if (kv.length == 2) m.put(kv[0].trim().replace("\"", ""), kv[1].trim().replace("\"", ""));
        }
        return m;
    }

    private boolean checkMethod(HttpExchange e, String m) throws IOException {
        if (!m.equals(e.getRequestMethod())) {
            sendError(e, 405, "Method not allowed");
            return false;
        }
        return true;
    }

    private void sendResponse(HttpExchange e, int code, String msg) throws IOException {
        e.getResponseHeaders().set("Content-Type", "application/json");
        byte[] b = msg.getBytes(StandardCharsets.UTF_8);
        e.sendResponseHeaders(code, b.length);
        e.getResponseBody().write(b);
        e.close();
    }

    private void sendError(HttpExchange e, int code, String msg) throws IOException {
        sendResponse(e, code, "{\"success\":false,\"message\":\"" + msg.replace("\"", "\\\"") + "\"}");
    }

    public void start() {
        server.start();
        System.out.println("Server started on port " + PORT);
    }

    public void stop() {
        server.stop(0);
    }

    public static void main(String[] args) {
        try {
            new AuthServer().start();
        } catch (IOException e) {
            System.err.println("Failed: " + e.getMessage());
        }
    }
}
