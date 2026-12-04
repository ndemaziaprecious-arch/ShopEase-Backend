package com.commerce.backend.auth.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.commerce.backend.auth.dto.UserSessionResponseDto;
import com.commerce.backend.auth.service.RefreshTokenService;

@RestController
@RequestMapping("/api/v1/auth/sessions")
public class UserSessionController {

    private final RefreshTokenService refreshTokenService;

    public UserSessionController(
            RefreshTokenService refreshTokenService) {
        this.refreshTokenService = refreshTokenService;
    }

    @GetMapping
    public List<UserSessionResponseDto> getSessions(
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        return refreshTokenService.getActiveSessions(userId);
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> revokeSession(
            @PathVariable UUID sessionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());

        refreshTokenService.revokeSession(sessionId, userId);

        return ResponseEntity.noContent().build();
    }
}