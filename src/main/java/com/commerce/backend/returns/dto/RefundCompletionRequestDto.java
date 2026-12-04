package com.commerce.backend.returns.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record RefundCompletionRequestDto(@NotBlank @Size(max=150) String reference) { }
