package com.commerce.backend.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import com.commerce.backend.auth.dto.UserSessionResponseDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.auth.entity.RefreshToken;
import com.commerce.backend.auth.repository.RefreshTokenRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserStatus;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.jwt.refresh-expiration}")
    private long refreshExpiration;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public String createRefreshToken(User user) {

        String rawToken = generateRawToken();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hashToken(rawToken));
        token.setExpiresAt(
                Instant.now().plusMillis(refreshExpiration)
        );

        refreshTokenRepository.save(token);

        return rawToken;
    }

    @Transactional
    public RefreshTokenRotationResult rotateRefreshToken(
            String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is required"
            );
        }

        String tokenHash = hashToken(rawToken);

        RefreshToken oldToken = refreshTokenRepository
                .findActiveTokenForUpdate(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid or revoked refresh token"
                ));

        Instant now = Instant.now();

        if (!oldToken.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token has expired"
            );
        }

        User user = oldToken.getUser();

        if (user.getAccountStatus() != UserStatus.ACTIVE
                || !user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account is not active"
            );
        }

        // Revoke the old token.
        oldToken.setRevokedAt(now);

        // Generate a replacement token.
        String newRawToken = generateRawToken();

        RefreshToken newToken = new RefreshToken();
        newToken.setUser(user);
        newToken.setTokenHash(hashToken(newRawToken));
        newToken.setExpiresAt(
                now.plusMillis(refreshExpiration)
        );

        refreshTokenRepository.save(newToken);

        return new RefreshTokenRotationResult(
                user,
                newRawToken
        );
    }

    @Transactional
    public void revokeRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawToken);

        refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNull(tokenHash)
                .ifPresent(token ->
                        token.setRevokedAt(Instant.now())
                );
    }

    private String generateRawToken() {

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }
    @Transactional(readOnly = true)
public List<UserSessionResponseDto> getActiveSessions(UUID userId) {

    return refreshTokenRepository
            .findByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                    userId,
                    Instant.now()
            )
            .stream()
            .map(token -> new UserSessionResponseDto(
                    token.getId(),
                    token.getCreatedAt(),
                    token.getExpiresAt()
            ))
            .toList();
}

@Transactional
public void revokeSession(UUID sessionId, UUID userId) {

    RefreshToken token = refreshTokenRepository
            .findByIdAndUser_IdAndRevokedAtIsNull(
                    sessionId,
                    userId
            )
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Session not found"
            ));

    token.setRevokedAt(Instant.now());
}

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }
}