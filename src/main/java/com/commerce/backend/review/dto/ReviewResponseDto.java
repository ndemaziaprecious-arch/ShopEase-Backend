package com.commerce.backend.review.dto;
import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.review.entity.ReviewStatus;
public record ReviewResponseDto(UUID id, UUID productId, UUID customerId, String customerFirstName, String customerLastName, UUID orderId, short rating, String title, String comment, ReviewStatus status, Instant createdAt) { }
