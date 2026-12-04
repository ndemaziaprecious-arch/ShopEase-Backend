package com.commerce.backend.payment.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.commerce.backend.payment.dto.VerifiedPaymentNotification;
import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Service
public class PaymentReconciliationService {

    private final PaymentTransactionRepository paymentRepository;
    private final List<PaymentGateway> gateways;
    private final PaymentConfirmationService confirmationService;

    public PaymentReconciliationService(
            PaymentTransactionRepository paymentRepository,
            List<PaymentGateway> gateways,
            PaymentConfirmationService confirmationService) {

        this.paymentRepository = paymentRepository;
        this.gateways = gateways;
        this.confirmationService = confirmationService;
    }

    public PaymentStatus reconcilePayment(UUID paymentId) {

        PaymentTransaction payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Payment transaction not found."));

        if (payment.getStatus() == PaymentStatus.SUCCESSFUL) {
            return PaymentStatus.SUCCESSFUL;
        }

        // Do not contact the provider before payment initiation.
        if (payment.getProviderReference() == null
                || payment.getProviderReference().isBlank()) {
            return payment.getStatus();
        }

        PaymentGateway gateway = gateways.stream()
                .filter(g -> g.getPaymentMethod()
                        == payment.getPaymentMethod())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Payment gateway not found."));

        // Ask the actual provider for the payment status.
        PaymentStatus providerStatus = gateway.checkStatus(payment);

        if (providerStatus == PaymentStatus.CANCELLED
                || providerStatus == PaymentStatus.INITIATED) {
            return providerStatus;
        }

        String eventId = "RECONCILIATION:"
                + payment.getProviderReference()
                + ":"
                + providerStatus.name();

        VerifiedPaymentNotification notification =
                new VerifiedPaymentNotification(
                        payment.getPaymentMethod(),
                        eventId,
                        payment.getTransactionReference(),
                        payment.getProviderReference(),
                        providerStatus,
                        BigDecimal.valueOf(payment.getAmountXaf()),
                        "XAF",
                        payment.getPhoneNumber()
                );

        confirmationService.confirmPayment(notification);

        return providerStatus;
    }
}