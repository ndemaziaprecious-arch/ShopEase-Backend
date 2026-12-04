package com.commerce.backend.payment.dto;

import com.commerce.backend.payment.entity.PaymentMethod;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record PaymentRequestDto(

        @NotNull
        UUID subscriptionId,

        @NotNull
        PaymentMethod paymentMethod,

        @NotBlank
        @Pattern(regexp = "^\\+?[1-9][0-9]{7,14}$",
                message = "Enter a valid international phone number.")
        String phoneNumber

) {}