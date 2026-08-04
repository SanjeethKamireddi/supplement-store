package com.ironfuel.store.controller;

import com.ironfuel.store.service.AdminKeyService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AdminKeyController {

    private final AdminKeyService adminKeys;

    public AdminKeyController(AdminKeyService adminKeys) { this.adminKeys = adminKeys; }

    @PostMapping("/admin/change-key")
    public Map<String, Object> change(@RequestBody ChangeRequest req) {
        adminKeys.change(req.currentKey, req.newKey);
        return Map.of("changed", true);
    }

    public static class ChangeRequest {
        public String currentKey;
        public String newKey;
    }
}