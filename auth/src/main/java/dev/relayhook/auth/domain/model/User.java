package dev.relayhook.auth.domain.model;

import java.time.Instant;
import java.util.UUID;

public class User {
    private final UUID id;
    private final String email;
    private final String passwordHash;
    private final Instant createdAt;

    private User(UUID id, String email, String passwordHash, Instant createdAt) {
        if (id == null) throw new IllegalArgumentException("id is required");
        if (email == null || !email.contains("@")) throw new IllegalArgumentException("email must be valid");
        if (passwordHash == null || passwordHash.isBlank()) throw new IllegalArgumentException("passwordHash is required");
        if (createdAt == null) throw new IllegalArgumentException("createdAt is required");

        this.id = id;
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public static User create(String email, String passwordHash) {
        return new User(UUID.randomUUID(), email, passwordHash, Instant.now());
    }

    public static User restore(UUID id, String email, String passwordHash, Instant createdAt) {
        return new User(id, email, passwordHash, createdAt);
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
}
