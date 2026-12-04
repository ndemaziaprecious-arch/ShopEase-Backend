package com.commerce.backend.payment.service;

import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;

public interface PaymentGateway {

    PaymentMethod getPaymentMethod();

    PaymentInitiationResult initiatePayment(
            PaymentTransaction payment);

    PaymentStatus checkStatus(PaymentTransaction payment);
}