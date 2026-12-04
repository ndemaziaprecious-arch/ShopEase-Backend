package com.commerce.backend.review.dto;
import com.commerce.backend.review.entity.ReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record ReviewModerationRequestDto(@NotNull ReviewStatus status, @Size(max=1000) String adminNote) { }
