package com.commerce.backend.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.auth.entity.EmailVerificationToken;

@Repository
public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, UUID> {

    Optional<EmailVerificationToken>
    findTopByUser_IdAndUsedAtIsNullOrderByCreatedAtDesc(UUID userId);

    void deleteByUser_Id(UUID userId);
}