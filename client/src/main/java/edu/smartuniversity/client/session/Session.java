package edu.smartuniversity.client.session;

public final class Session {
    private static final Session INSTANCE = new Session();

    private String sessionToken;
    private String username;
    private String fullName;
    private String role;

    private Session() {
    }

    public static Session getInstance() {
        return INSTANCE;
    }

    public void set(String sessionToken, String username, String fullName, String role) {
        this.sessionToken = sessionToken;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public void clear() {
        this.sessionToken = null;
        this.username = null;
        this.fullName = null;
        this.role = null;
    }

    public boolean isLoggedIn() {
        return sessionToken != null && !sessionToken.isBlank();
    }
}
