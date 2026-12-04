package com.commerce.backend.order.dto;

import com.commerce.backend.order.entity.OrderPaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record CheckoutRequestDto(
    @NotBlank @Size(max=150) String recipientName,
    @NotBlank @Pattern(regexp="^\\+?[1-9][0-9]{7,14}$", message="Enter a valid international phone number.") String recipientPhone,
    @NotBlank @Size(max=250) String addressLine1,
    @Size(max=250) String addressLine2,
    @NotBlank @Size(max=100) String city,
    @NotBlank @Size(max=100) String region,
    @Size(max=100) String country,
    @Size(max=1000) String deliveryNote,
    @NotNull OrderPaymentMethod paymentMethod
) { }
