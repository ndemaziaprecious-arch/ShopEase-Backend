package com.commerce.backend.order.entity;
public enum OrderStatus {
    PENDING_PAYMENT, CONFIRMED, PROCESSING, SHIPPED, DELIVERED,
    CANCELLED, RETURN_REQUESTED, REFUNDED
}
