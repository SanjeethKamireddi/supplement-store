package com.ironfuel.store.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import com.ironfuel.store.model.AppUser;
import com.ironfuel.store.repo.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Turns a Firebase ID token into one of our own user records.
 *
 * The token proves WHO someone is. The OWNER_IDENTIFIERS env var decides WHAT
 * they're allowed to do. Nothing the browser sends can influence the role.
 */
@Service
public class AuthService {

    private final AppUserRepository users;

    @Value("${auth.enabled:false}")       private boolean enabled;
    @Value("${auth.owner-identifiers:}")  private String ownerIdentifiers;

    public AuthService(AppUserRepository users) { this.users = users; }

    public boolean isEnabled() { return enabled; }

    public Optional<AppUser> resolve(String idToken) {
        if (!enabled || idToken == null || idToken.isBlank()) return Optional.empty();
        try {
            FirebaseToken t = FirebaseAuth.getInstance().verifyIdToken(idToken);
            String uid = t.getUid();
            String email = t.getEmail();
            String phone = (String) t.getClaims().get("phone_number");

            AppUser u = users.findById(uid).orElseGet(() -> {
                AppUser fresh = new AppUser();
                fresh.setUid(uid);
                return fresh;
            });
            u.setEmail(email);
            u.setPhone(phone);
            u.setDisplayName(t.getName());
            u.setLastLoginAt(Instant.now());
            // Recomputed on every call, so editing the env var takes effect on next sign-in.
            u.setRole(isOwner(email, phone) ? "OWNER" : "CUSTOMER");
            return Optional.of(users.save(u));
        } catch (Exception e) {
            return Optional.empty();   // bad or expired token
        }
    }

    private boolean isOwner(String email, String phone) {
        if (ownerIdentifiers == null || ownerIdentifiers.isBlank()) return false;
        List<String> allowed = Arrays.stream(ownerIdentifiers.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        return allowed.stream().anyMatch(a ->
                (email != null && a.equalsIgnoreCase(email)) ||
                (phone != null && !normalise(a).isEmpty() && normalise(a).equals(normalise(phone))));
    }

    /** Compare phone numbers by digits only, so "+91 98765 43210" == "919876543210". */
    private String normalise(String s) { return s == null ? "" : s.replaceAll("[^0-9]", ""); }
}
