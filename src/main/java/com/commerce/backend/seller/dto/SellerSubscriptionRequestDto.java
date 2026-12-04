package com.commerce.backend.seller.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record SellerSubscriptionRequestDto(

        @NotNull(message = "Please select a subscription plan")
        UUID planId

) {}