package com.commerce.backend.delivery.dto;
import com.commerce.backend.delivery.entity.DeliveryStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record DeliveryUpdateRequestDto(@Size(max=120) String carrier, @Size(max=120) String trackingCode, @NotNull DeliveryStatus status, @Size(max=1000) String deliveryNote) { }
