package com.commerce.backend.auth.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;



import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import com.commerce.backend.auth.entity.RefreshToken;

@Repository
public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    Optional<RefreshToken> findByTokenHashAndRevokedAtIsNull(
            String tokenHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM RefreshToken r
            WHERE r.tokenHash = :tokenHash
            AND r.revokedAt IS NULL
            """)
    Optional<RefreshToken> findActiveTokenForUpdate(
            @Param("tokenHash") String tokenHash
    );

    List<RefreshToken> findByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
            UUID userId,
            Instant currentTime
    );

    Optional<RefreshToken> findByIdAndUser_IdAndRevokedAtIsNull(
            UUID sessionId,
            UUID userId
    );

    long deleteByExpiresAtBefore(Instant currentTime);
}