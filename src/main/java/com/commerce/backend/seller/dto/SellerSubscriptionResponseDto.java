package com.commerce.backend.seller.dto;

import java.time.Instant;
import java.util.UUID;

import com.commerce.backend.seller.entity.SellerSubscriptionStatus;

public record SellerSubscriptionResponseDto(

        UUID id,

        UUID sellerId,

        UUID planId,

        String planName,

        Long priceXaf,

        Integer productLimit,

        SellerSubscriptionStatus status,

        Instant startedAt,

        Instant expiresAt,

        Instant createdAt

) {}