package com.commerce.backend.seller.dto;

import java.util.UUID;

public record SellerSubscriptionPlanResponseDto(

        UUID id,

        String name,

        String code,

        String description,

        Long priceXaf,

        Integer productLimit,

        Integer durationDays

) {}