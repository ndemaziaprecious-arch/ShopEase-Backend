package com.commerce.backend.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.auth.entity.PasswordResetToken;

@Repository
public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID> {

    Optional<PasswordResetToken> findTopByUser_IdAndUsedAtIsNullOrderByCreatedAtDesc(
            UUID userId
    );

    void deleteByUser_Id(UUID userId);
}