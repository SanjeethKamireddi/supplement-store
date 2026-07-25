package com.ironfuel.store.controller;

import com.ironfuel.store.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** How the storefront learns who it's talking to, and whether to show the dashboard. */
@RestController
@RequestMapping("/api")
public class MeController {

    private final AuthService auth;

    public MeController(AuthService auth) { this.auth = auth; }

    @GetMapping("/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String header) {
        String token = (header != null && header.startsWith("Bearer ")) ? header.substring(7) : null;
        return auth.resolve(token)
                .map(u -> Map.<String, Object>of(
                        "signedIn", true,
                        "role", u.getRole(),
                        "email", u.getEmail() == null ? "" : u.getEmail(),
                        "name", u.getDisplayName() == null ? "" : u.getDisplayName()))
                .orElse(Map.of("signedIn", false, "role", "GUEST", "email", "", "name", ""));
    }
}
