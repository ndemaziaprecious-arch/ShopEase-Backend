package com.commerce.backend.notification.dto;
import java.time.Instant;
import java.util.UUID;
public record NotificationResponseDto(UUID id, String type, String title, String message, String resourceType, UUID resourceId, boolean read, Instant createdAt) { }
