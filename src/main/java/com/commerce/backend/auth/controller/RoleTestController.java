package com.commerce.backend.auth.controller;

import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class RoleTestController {

    @GetMapping("/customer")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Map<String, String> customerAccess() {
        return Map.of(
                "message", "Welcome! You have CUSTOMER access."
        );
    }

    @GetMapping("/seller")
    @PreAuthorize("hasRole('SELLER')")
    public Map<String, String> sellerAccess() {
        return Map.of(
                "message", "Welcome! You have SELLER access."
        );
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> adminAccess() {
        return Map.of(
                "message", "Welcome! You have ADMIN access."
        );
    }
}