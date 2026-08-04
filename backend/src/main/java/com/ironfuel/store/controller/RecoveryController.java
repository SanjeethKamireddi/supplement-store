package com.ironfuel.store.controller;

import com.ironfuel.store.service.AdminKeyService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Forgot-password endpoints. Deliberately public (NOT under /api/admin/**):
 * a locked-out owner can't authenticate. Safety comes from the emailed code —
 * only whoever reads the owner inbox can complete a reset.
 */
@RestController
@RequestMapping("/api/recovery")
public class RecoveryController {

    private final AdminKeyService adminKeys;

    public RecoveryController(AdminKeyService adminKeys) { this.adminKeys = adminKeys; }

    @GetMapping("/available")
    public Map<String, Object> available() {
        return Map.of("available", adminKeys.resetConfigured());
    }

    @PostMapping("/forgot")
    public Map<String, Object> forgot() {
        adminKeys.requestReset();
        return Map.of("sent", true);
    }

    @PostMapping("/reset")
    public Map<String, Object> reset(@RequestBody ResetRequest req) {
        adminKeys.resetWithCode(req.code, req.newKey);
        return Map.of("reset", true);
    }

    public static class ResetRequest {
        public String code;
        public String newKey;
    }
}