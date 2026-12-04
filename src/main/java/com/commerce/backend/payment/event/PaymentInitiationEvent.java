package com.commerce.backend.payment.event;

import java.util.UUID;

public record PaymentInitiationEvent(UUID paymentId) {
}