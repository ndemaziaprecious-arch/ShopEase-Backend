package com.commerce.backend.payment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.payment.entity.PaymentTransaction;
import com.commerce.backend.payment.repository.PaymentTransactionRepository;

import java.util.UUID;

@Service
public class MtnPaymentReferenceService {

    private final PaymentTransactionRepository paymentRepository;

    public MtnPaymentReferenceService(
            PaymentTransactionRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String persistReference(UUID paymentId) {

        PaymentTransaction payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment transaction not found."));

        String reference = payment.getId().toString();

        if (payment.getProviderReference() != null
                && !payment.getProviderReference().equals(reference)) {
            throw new IllegalStateException(
                    "Payment already has a different provider reference.");
        }

        payment.setProviderReference(reference);

        paymentRepository.saveAndFlush(payment);

        return reference;
    }
}