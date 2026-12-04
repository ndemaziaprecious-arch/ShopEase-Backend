package com.commerce.backend.auth.service;

import java.time.Instant;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.auth.dto.ResetPasswordRequestDto;
import com.commerce.backend.auth.entity.PasswordResetToken;
import com.commerce.backend.auth.repository.PasswordResetTokenRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class ResetPasswordService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public ResetPasswordService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public boolean resetPassword(ResetPasswordRequestDto request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElse(null);

        if (user == null) {
            return false;
        }

        PasswordResetToken token = tokenRepository
                .findTopByUser_IdAndUsedAtIsNullOrderByCreatedAtDesc(
                        user.getId()
                )
                .orElse(null);

        if (token == null) {
            return false;
        }

        if (token.getAttempts() >= 5) {
            return false;
        }

        if (Instant.now().isAfter(token.getExpiresAt())) {
            return false;
        }

        if (!passwordEncoder.matches(
                request.getCode(),
                token.getTokenHash())) {

            token.setAttempts(token.getAttempts() + 1);
            tokenRepository.save(token);

            return false;
        }

        user.setPasswordHash(
                passwordEncoder.encode(request.getNewPassword())
        );

        token.setUsedAt(Instant.now());

        userRepository.save(user);
        tokenRepository.save(token);

        return true;
    }
}