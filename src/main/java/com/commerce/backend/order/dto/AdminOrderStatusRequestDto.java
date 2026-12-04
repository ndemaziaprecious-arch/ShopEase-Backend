package com.commerce.backend.order.dto;
import com.commerce.backend.order.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record AdminOrderStatusRequestDto(@NotNull OrderStatus status, @Size(max=1000) String note) { }
