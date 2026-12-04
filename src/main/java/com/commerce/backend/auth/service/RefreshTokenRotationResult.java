package com.commerce.backend.auth.service;

import com.commerce.backend.user.entity.User;

public record RefreshTokenRotationResult(
        User user,
        String refreshToken
) {}