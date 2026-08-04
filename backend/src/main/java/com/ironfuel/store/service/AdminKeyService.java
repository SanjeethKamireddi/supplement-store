package com.ironfuel.store.service;

import com.ironfuel.store.model.AdminCredential;
import com.ironfuel.store.repo.AdminCredentialRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import java.time.Duration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;

/**
 * Dashboard password, stored in the DB as a BCrypt hash so the owner can
 * change it from the dashboard. Seeded from ADMIN_KEY on first boot.
 * Recovery: set ADMIN_KEY_RESET=true, restart, then remove the flag.
 */
@Service
public class AdminKeyService {

    private static final Logger log = LoggerFactory.getLogger(AdminKeyService.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final AdminCredentialRepository repo;

    @Value("${app.admin-key:changeme}") private String envKey;
    @Value("${app.admin-key-reset:false}") private boolean reset;
    @Value("${app.owner-email:}") private String ownerEmail;
    @Value("${spring.mail.username:}") private String mailFrom;

    private final JavaMailSender mail;
    private final SecureRandom random = new SecureRandom();

    public AdminKeyService(AdminCredentialRepository repo, JavaMailSender mail) {
        this.repo = repo;
        this.mail = mail;
    }

    @PostConstruct
    void bootstrap() {
        try {
            AdminCredential cred = repo.findById("admin").orElse(null);
            if (cred == null || reset) {
                AdminCredential fresh = cred == null ? new AdminCredential() : cred;
                fresh.setKeyHash(encoder.encode(envKey));
                fresh.setUpdatedAt(Instant.now());
                repo.save(fresh);
                log.info(cred == null
                        ? "Admin password initialised from ADMIN_KEY env var"
                        : "Admin password RESET from ADMIN_KEY env var (remove ADMIN_KEY_RESET)");
            }
        } catch (Exception e) {
            log.error("Admin key bootstrap failed: {}", e.getMessage());
        }
    }

    public boolean matches(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) return false;
        return repo.findById("admin")
                .map(c -> encoder.matches(rawKey, c.getKeyHash()))
                .orElseGet(() -> envKey.equals(rawKey));   // pre-bootstrap fallback
    }
    public boolean resetConfigured() {
        return ownerEmail != null && !ownerEmail.isBlank()
                && mailFrom != null && !mailFrom.isBlank();
    }

    /** "Forgot password": email a 6-digit code to the configured owner email. */
    public void requestReset() {
        if (!resetConfigured())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Password reset by email isn't set up. Contact the site admin.");
        AdminCredential cred = repo.findById("admin").orElseGet(AdminCredential::new);

        // Light rate-limit: while a code is still valid for >9 minutes, don't re-send.
        if (cred.getResetExpiresAt() != null
                && cred.getResetExpiresAt().isAfter(Instant.now().plus(Duration.ofMinutes(9))))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "A code was just sent. Check the email (and spam) or wait a minute.");

        String code = String.format("%06d", random.nextInt(1_000_000));
        cred.setResetCodeHash(encoder.encode(code));
        cred.setResetExpiresAt(Instant.now().plus(Duration.ofMinutes(10)));
        cred.setResetAttempts(0);
        repo.save(cred);

        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(mailFrom);
        m.setTo(ownerEmail);
        m.setSubject("Dashboard password reset code");
        m.setText("Your dashboard password reset code is: " + code
                + "\n\nIt is valid for 10 minutes. If you didn't request this, ignore this email.");
        mail.send(m);
        log.info("Password reset code emailed to owner");
    }

    /** Complete the reset with the emailed code. */
    public void resetWithCode(String code, String newKey) {
        AdminCredential cred = repo.findById("admin")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No reset in progress"));
        if (cred.getResetCodeHash() == null || cred.getResetExpiresAt() == null
                || cred.getResetExpiresAt().isBefore(Instant.now()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code expired — request a new one");
        if (cred.getResetAttempts() >= 5) {
            cred.setResetCodeHash(null); cred.setResetExpiresAt(null); repo.save(cred);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many tries — request a new code");
        }
        if (code == null || !encoder.matches(code.trim(), cred.getResetCodeHash())) {
            cred.setResetAttempts(cred.getResetAttempts() + 1);
            repo.save(cred);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That code isn't right");
        }
        if (newKey == null || newKey.trim().length() < 8)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be at least 8 characters");
        cred.setKeyHash(encoder.encode(newKey.trim()));
        cred.setResetCodeHash(null);
        cred.setResetExpiresAt(null);
        cred.setResetAttempts(0);
        cred.setUpdatedAt(Instant.now());
        repo.save(cred);
        log.info("Admin password reset via emailed code");
    }

    public void change(String currentKey, String newKey) {
        if (!matches(currentKey))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Current password is incorrect");
        if (newKey == null || newKey.trim().length() < 8)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be at least 8 characters");
        AdminCredential cred = repo.findById("admin").orElseGet(AdminCredential::new);
        cred.setKeyHash(encoder.encode(newKey.trim()));
        cred.setUpdatedAt(Instant.now());
        repo.save(cred);
        log.info("Admin password changed from the dashboard");
    }
}