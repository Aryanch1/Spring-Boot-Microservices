package com.aryanmouli.auth;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name = "app_users")
public class AppUser {
    @Id private String id = UUID.randomUUID().toString();
    @Column(nullable = false) private String displayName;
    @Column(nullable = false, unique = true) private String email;
    /** PBKDF2 hash in "iterations:salt:hash" form. Plaintext passwords are never stored. */
    @Column(nullable = false) private String passwordHash;
    private Instant createdAt = Instant.now();
    protected AppUser() {}
    public AppUser(String displayName, String email, String passwordHash) {
        this.displayName = displayName; this.email = email; this.passwordHash = passwordHash;
    }
    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
}
