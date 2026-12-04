package com.commerce.backend.seller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SellerReviewRequestDto(

        @NotNull(message = "Review decision is required")
        SellerReviewDecision decision,

        @Size(max = 1000, message = "Rejection reason cannot exceed 1000 characters")
        String rejectionReason

) {}