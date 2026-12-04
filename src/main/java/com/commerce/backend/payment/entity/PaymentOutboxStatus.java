package com.commerce.backend.payment.entity;

public enum PaymentOutboxStatus {

    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED
}