package com.commerce.backend.auth.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.commerce.backend.auth.dto.LoginResponseDto;
import com.commerce.backend.auth.dto.RefreshTokenRequestDto;
import com.commerce.backend.auth.service.JwtService;
import com.commerce.backend.auth.service.RefreshTokenRotationResult;
import com.commerce.backend.auth.service.RefreshTokenService;
import com.commerce.backend.user.mapper.UserMapper;

@RestController
@RequestMapping("/api/v1/auth")
public class RefreshTokenController {

    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public RefreshTokenController(
            RefreshTokenService refreshTokenService,
            JwtService jwtService,
            UserMapper userMapper) {

        this.refreshTokenService = refreshTokenService;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @PostMapping("/refresh")
    public LoginResponseDto refresh(
            @Valid @RequestBody RefreshTokenRequestDto request) {

        RefreshTokenRotationResult result =
                refreshTokenService.rotateRefreshToken(
                        request.refreshToken()
                );

        String newAccessToken =
                jwtService.generateAccessToken(result.user());

        return new LoginResponseDto(
                newAccessToken,
                result.refreshToken(),
                "Bearer",
                900,
                userMapper.toResponseDto(result.user())
        );
    }
}