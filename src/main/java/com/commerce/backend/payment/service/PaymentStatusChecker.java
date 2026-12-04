package com.commerce.backend.payment.service;

import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;

public interface PaymentStatusChecker {

    PaymentStatus checkStatus(PaymentTransaction payment);
}