package com.commerce.backend.returns.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record ReturnReviewRequestDto(@NotNull Boolean approved, @Size(max=1000) String adminNote) { }
