package com.ironfuel.store.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "app_users")
public class AppUser {

    @Id
    private String uid;                 // Firebase UID — the stable identity

    private String email;
    private String phone;
    private String displayName;

    @Column(nullable = false)
    private String role = "CUSTOMER";   // CUSTOMER | OWNER — decided by the server, never the client

    private Instant createdAt = Instant.now();
    private Instant lastLoginAt = Instant.now();

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant t) { this.lastLoginAt = t; }
    public boolean isOwner() { return "OWNER".equals(role); }
}
