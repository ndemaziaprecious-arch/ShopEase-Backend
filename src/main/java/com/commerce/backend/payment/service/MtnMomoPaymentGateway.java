package com.commerce.backend.payment.service;

import org.springframework.stereotype.Component;

import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;

@Component
public class MtnMomoPaymentGateway implements PaymentGateway {

    private final MtnMomoPaymentService paymentService;

    public MtnMomoPaymentGateway(
            MtnMomoPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Override
    public PaymentMethod getPaymentMethod() {
        return PaymentMethod.MTN_MOMO;
    }

    @Override
    public PaymentInitiationResult initiatePayment(
            PaymentTransaction payment) {

        paymentService.requestPayment(payment);

        return new PaymentInitiationResult(
                payment.getProviderReference(),
                PaymentStatus.PENDING
        );
    }

    @Override
    public PaymentStatus checkStatus(
            PaymentTransaction payment) {

        return paymentService.checkPaymentStatus(payment);
    }
}