package com.commerce.backend.payment.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.commerce.backend.payment.entity.PaymentMethod;

@Component
public class PaymentGatewayFactory {

    private final Map<PaymentMethod, PaymentGateway> gateways =
            new EnumMap<>(PaymentMethod.class);

    public PaymentGatewayFactory(List<PaymentGateway> gatewayList) {

        for (PaymentGateway gateway : gatewayList) {

            PaymentGateway previous = gateways.put(
                    gateway.getPaymentMethod(),
                    gateway
            );

            if (previous != null) {
                throw new IllegalStateException(
                        "Multiple payment gateways configured for "
                                + gateway.getPaymentMethod()
                );
            }
        }
    }

    public PaymentGateway getGateway(PaymentMethod paymentMethod) {

        PaymentGateway gateway = gateways.get(paymentMethod);

        if (gateway == null) {
            throw new IllegalArgumentException(
                    "No payment gateway configured for "
                            + paymentMethod
            );
        }

        return gateway;
    }
}