package com.ironfuel.store.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Single-row table holding the (hashed) dashboard password. */
@Entity
@Table(name = "admin_credentials")
public class AdminCredential {

    @Id
    private String id = "admin";          // always exactly one row

    @Column(nullable = false, length = 100)
    private String keyHash;               // BCrypt hash — never the plain key

    private Instant updatedAt = Instant.now();
    // forgot-password reset code (hashed), its expiry, and attempt counter
    private String resetCodeHash;
    private Instant resetExpiresAt;
    private int resetAttempts = 0;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getKeyHash() { return keyHash; }
    public void setKeyHash(String keyHash) { this.keyHash = keyHash; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getResetCodeHash() { return resetCodeHash; }
    public void setResetCodeHash(String resetCodeHash) { this.resetCodeHash = resetCodeHash; }
    public Instant getResetExpiresAt() { return resetExpiresAt; }
    public void setResetExpiresAt(Instant resetExpiresAt) { this.resetExpiresAt = resetExpiresAt; }
    public int getResetAttempts() { return resetAttempts; }
    public void setResetAttempts(int resetAttempts) { this.resetAttempts = resetAttempts; }
}