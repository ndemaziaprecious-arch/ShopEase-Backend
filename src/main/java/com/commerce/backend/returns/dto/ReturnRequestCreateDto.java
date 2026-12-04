package com.commerce.backend.returns.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record ReturnRequestCreateDto(@NotBlank @Size(max=1000) String reason) { }
