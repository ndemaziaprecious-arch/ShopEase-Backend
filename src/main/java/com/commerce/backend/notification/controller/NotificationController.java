package com.commerce.backend.notification.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.commerce.backend.notification.dto.NotificationResponseDto;
import com.commerce.backend.notification.service.NotificationService;

@RestController
@RequestMapping("/api/v1/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service = service; }
    @GetMapping public List<NotificationResponseDto> list(@AuthenticationPrincipal Jwt jwt) { return service.list(userId(jwt)); }
    @GetMapping("/unread-count") public Map<String, Long> unread(@AuthenticationPrincipal Jwt jwt) { return Map.of("count", service.unreadCount(userId(jwt))); }
    @PatchMapping("/{id}/read") public NotificationResponseDto markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { return service.markRead(userId(jwt), id); }
    @PatchMapping("/read-all") public void markAll(@AuthenticationPrincipal Jwt jwt) { service.markAllRead(userId(jwt)); }
    private UUID userId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
