package edu.smartuniversity.shared.models;

/**
 * A system account. The password is only ever stored/transported as a hash.
 *
 * @param userId       primary key
 * @param username     unique login name
 * @param passwordHash hash of the password (never the plain password)
 * @param fullName     display name
 * @param email        unique contact email
 * @param role         authorization role
 */
public record User(
        int userId,
        String username,
        String passwordHash,
        String fullName,
        String email,
        Role role) {
}
