package com.commerce.backend.seller.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.entity.SellerSubscription;
import com.commerce.backend.seller.entity.SellerSubscriptionStatus;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.seller.repository.SellerSubscriptionRepository;

@Service
public class SellerSubscriptionAccessService {

    private final SellerRepository sellerRepository;
    private final SellerSubscriptionRepository subscriptionRepository;

    public SellerSubscriptionAccessService(
            SellerRepository sellerRepository,
            SellerSubscriptionRepository subscriptionRepository) {

        this.sellerRepository = sellerRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    public Seller getApprovedSeller(UUID userId) {

        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Seller account not found."
                ));

        if (seller.getStatus() != SellerStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your seller account is not approved."
            );
        }

        return seller;
    }

    public SellerSubscription getActiveSubscription(Seller seller) {

        return subscriptionRepository
                .findFirstBySeller_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                        seller.getId(),
                        SellerSubscriptionStatus.ACTIVE,
                        Instant.now()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "An active seller subscription is required."
                ));
    }

    public SellerSubscription verifySellerAccess(UUID userId) {

        Seller seller = getApprovedSeller(userId);

        return getActiveSubscription(seller);
    }
}