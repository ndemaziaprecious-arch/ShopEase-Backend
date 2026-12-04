package com.commerce.backend.payment.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

@Service
public class PaymentInitiationUpdateService {

    private final PaymentTransactionRepository paymentRepository;

    public PaymentInitiationUpdateService(
            PaymentTransactionRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public void markPending(UUID paymentId, String providerReference) {

        var payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + paymentId
                ));

        if (payment.getStatus() != PaymentStatus.INITIATED) {
            return;
        }

        payment.setProviderReference(providerReference);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setFailureReason(null);

        paymentRepository.save(payment);
    }

    @Transactional
    public void markUncertain(UUID paymentId) {

        var payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + paymentId
                ));

        if (payment.getStatus() == PaymentStatus.INITIATED) {
            payment.setStatus(PaymentStatus.PENDING);
            payment.setFailureReason(
                    "Payment initiation could not be confirmed. "
                    + "Transaction status must be checked with the provider."
            );

            paymentRepository.save(payment);
        }
    }
}