package com.commerce.backend.seller.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.seller.dto.SellerSubscriptionRequestDto;
import com.commerce.backend.seller.dto.SellerSubscriptionResponseDto;
import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.entity.SellerSubscription;
import com.commerce.backend.seller.entity.SellerSubscriptionPlan;
import com.commerce.backend.seller.entity.SellerSubscriptionStatus;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.seller.repository.SellerSubscriptionPlanRepository;
import com.commerce.backend.seller.repository.SellerSubscriptionRepository;

@Service
@Transactional
public class SellerSubscriptionService {

    private final SellerRepository sellerRepository;
    private final SellerSubscriptionPlanRepository planRepository;
    private final SellerSubscriptionRepository subscriptionRepository;

    public SellerSubscriptionService(
            SellerRepository sellerRepository,
            SellerSubscriptionPlanRepository planRepository,
            SellerSubscriptionRepository subscriptionRepository) {

        this.sellerRepository = sellerRepository;
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    // ============================================
    // SUBSCRIPTION HISTORY
    // ============================================

    @Transactional(readOnly = true)
    public List<SellerSubscriptionResponseDto> getSubscriptionHistory(
            UUID userId) {

        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller account not found."
                ));

        return subscriptionRepository
                .findBySeller_IdOrderByCreatedAtDesc(seller.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    // ============================================
    // CURRENT ACTIVE SUBSCRIPTION
    // ============================================

    @Transactional(readOnly = true)
    public SellerSubscriptionResponseDto getCurrentSubscription(
            UUID userId) {

        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller account not found."
                ));

        SellerSubscription subscription = subscriptionRepository
                .findFirstBySeller_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                        seller.getId(),
                        SellerSubscriptionStatus.ACTIVE,
                        Instant.now()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No active subscription found."
                ));

        return toDto(subscription);
    }

    // ============================================
    // DTO MAPPING
    // ============================================

    private SellerSubscriptionResponseDto toDto(
            SellerSubscription subscription) {

        return new SellerSubscriptionResponseDto(
                subscription.getId(),
                subscription.getSeller().getId(),
                subscription.getPlan().getId(),
                subscription.getPlan().getName(),
                subscription.getPlan().getPriceXaf(),
                subscription.getPlan().getProductLimit(),
                subscription.getStatus(),
                subscription.getStartedAt(),
                subscription.getExpiresAt(),
                subscription.getCreatedAt()
        );
    }

    // ============================================
    // SELECT SUBSCRIPTION PLAN
    // ============================================

    public SellerSubscriptionResponseDto selectPlan(
            UUID userId,
            SellerSubscriptionRequestDto request) {

        // 1. Find seller account.

        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller application not found."
                ));

        // 2. Ensure seller has been approved.

        if (seller.getStatus() != SellerStatus.APPROVED) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your seller application must be approved before selecting a subscription."
            );
        }

        // 3. Prevent selecting another plan while an active
        // subscription already exists.

        boolean hasActiveSubscription =
                subscriptionRepository
                        .existsBySeller_IdAndStatusAndExpiresAtAfter(
                                seller.getId(),
                                SellerSubscriptionStatus.ACTIVE,
                                Instant.now()
                        );

        if (hasActiveSubscription) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You already have an active subscription."
            );
        }

        // 4. Retrieve the requested plan.

        SellerSubscriptionPlan plan = planRepository
                .findById(request.planId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription plan not found."
                ));

        if (!plan.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This subscription plan is not available."
            );
        }

        // 5. Check whether the seller already has a pending
        // subscription.

        var pendingSubscription =
                subscriptionRepository
                        .findFirstBySeller_IdAndStatusOrderByCreatedAtDesc(
                                seller.getId(),
                                SellerSubscriptionStatus.PENDING_PAYMENT
                        );

        if (pendingSubscription.isPresent()) {

            SellerSubscription existing = pendingSubscription.get();

            // If the seller selected the same plan, return the
            // existing subscription instead of creating another.

            if (existing.getPlan().getId().equals(plan.getId())) {

                return toDto(existing);
            }

            // Do not silently replace a pending subscription
            // with a different plan.

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You already have a subscription awaiting payment. "
                    + "Please complete or resolve that payment first."
            );
        }

        // 6. Create a new pending subscription.

        SellerSubscription subscription = new SellerSubscription();

        subscription.setSeller(seller);
        subscription.setPlan(plan);
        subscription.setStatus(
                SellerSubscriptionStatus.PENDING_PAYMENT
        );

        // 7. Save subscription.

        SellerSubscription savedSubscription =
                subscriptionRepository.save(subscription);

        // 8. Return subscription details.

        return toDto(savedSubscription);
    }
}