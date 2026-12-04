package com.commerce.backend.auth.dto;

import com.commerce.backend.user.dto.UserResponseDto;

public record LoginResponseDto(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserResponseDto user
) {}