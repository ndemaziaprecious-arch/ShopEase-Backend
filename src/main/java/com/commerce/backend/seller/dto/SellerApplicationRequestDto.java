package com.commerce.backend.seller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SellerApplicationRequestDto(

        @NotBlank(message = "Business name is required")
        @Size(max = 150)
        String businessName,

        @NotBlank(message = "Business email is required")
        @Email(message = "Enter a valid business email")
        @Size(max = 255)
        String businessEmail,

        @NotBlank(message = "Business phone is required")
        @Size(max = 20)
        String businessPhone,

        @Size(max = 100)
        String businessRegistrationNumber,

        @NotBlank(message = "Business address is required")
        String businessAddress,

        @Size(max = 2000)
        String businessDescription

) {}