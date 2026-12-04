package com.commerce.backend.seller.dto;

import java.time.Instant;
import java.util.UUID;

import com.commerce.backend.seller.entity.SellerStatus;

public record SellerResponseDto(

        UUID id,

        UUID userId,

        String firstName,

        String lastName,

        String email,

        String businessName,

        String businessEmail,

        String businessPhone,

        String businessRegistrationNumber,

        String businessAddress,

        String businessDescription,

        SellerStatus status,

        UUID reviewedBy,

        Instant reviewedAt,

        String rejectionReason,

        Instant createdAt,

        Instant updatedAt

) {}