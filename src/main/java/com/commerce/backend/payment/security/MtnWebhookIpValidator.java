package com.commerce.backend.payment.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

@Component
public class MtnWebhookIpValidator {

    private final List<IpAddressMatcher> allowedAddresses;

    public MtnWebhookIpValidator(
            @Value("${payment.mtn.webhook.allowed-cidrs:}")
            List<String> allowedCidrs) {

        try {

            this.allowedAddresses = allowedCidrs.stream()
                    .filter(cidr -> cidr != null && !cidr.isBlank())
                    .map(IpAddressMatcher::new)
                    .toList();

        } catch (IllegalArgumentException exception) {

            throw new IllegalStateException(
                    "Invalid MTN webhook IP allowlist configuration.",
                    exception
            );
        }
    }

    public boolean isAllowed(String remoteAddress) {

        if (remoteAddress == null || remoteAddress.isBlank()) {
            return false;
        }

        return allowedAddresses.stream()
                .anyMatch(matcher -> matcher.matches(remoteAddress));
    }
}