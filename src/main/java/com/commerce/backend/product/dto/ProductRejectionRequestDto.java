package com.commerce.backend.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductRejectionRequestDto(

        @NotBlank(message = "A rejection reason is required.")

        @Size(
                max = 1000,
                message = "Rejection reason cannot exceed 1000 characters."
        )
        String reason

) {
}