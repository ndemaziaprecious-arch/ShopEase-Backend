package com.commerce.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequestDto(

        @NotBlank(message = "Refresh token is required")
        @Size(max = 200)
        String refreshToken

) {}