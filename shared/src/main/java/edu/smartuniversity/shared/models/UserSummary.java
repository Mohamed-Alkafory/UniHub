package edu.smartuniversity.shared.models;

/**
 * Public view of an account, safe to send to a client. It deliberately omits the password hash.
 */
public record UserSummary(
        int userId,
        String username,
        String fullName,
        String email,
        Role role) {
}
