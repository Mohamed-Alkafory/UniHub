package edu.smartuniversity.server.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Minimal password hashing for the scaffolding.
 *
 * <p>The seed data stores SHA-256 hex digests, never plain passwords. This is intentionally
 * simple so the team can start; before any real deployment, switch to a slow, salted algorithm
 * such as PBKDF2, bcrypt or Argon2. See {@code TODO(logic)} (owner: server logic &amp;
 * integration / authentication).</p>
 */
public final class PasswordHasher {

    private PasswordHasher() {
    }

    /** Returns the lowercase hex SHA-256 digest of the UTF-8 encoded raw password. */
    public static String sha256Hex(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by the JVM but unavailable", e);
        }
    }

    /** Constant-time comparison of a raw password against a stored hash. */
    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        byte[] computed = sha256Hex(rawPassword).getBytes(StandardCharsets.UTF_8);
        byte[] stored = storedHash.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(computed, stored);
    }
}
