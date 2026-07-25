package com.ironfuel.store.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

/**
 * Boots the Firebase Admin SDK from a service-account JSON supplied via the
 * FIREBASE_CREDENTIALS env var. If auth is disabled, this quietly does nothing
 * and the app falls back to the admin-key header.
 */
@Component
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${auth.enabled:false}")         private boolean enabled;
    @Value("${auth.firebase-credentials:}") private String credentialsJson;

    @PostConstruct
    public void init() {
        if (!enabled) {
            log.info("Auth disabled - admin routes fall back to the X-Admin-Key header");
            return;
        }
        if (credentialsJson == null || credentialsJson.isBlank()) {
            log.error("auth.enabled=true but FIREBASE_CREDENTIALS is empty - admin routes will reject everyone");
            return;
        }
        try {
            if (FirebaseApp.getApps().isEmpty()) {
                GoogleCredentials creds = GoogleCredentials.fromStream(
                        new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8)));
                FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(creds).build());
                log.info("Firebase initialised");
            }
        } catch (Exception e) {
            log.error("Firebase init failed: {}", e.getMessage());
        }
    }
}
