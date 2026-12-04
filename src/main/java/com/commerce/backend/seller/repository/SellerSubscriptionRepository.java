package com.commerce.backend.seller.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import com.commerce.backend.seller.entity.SellerSubscription;
import com.commerce.backend.seller.entity.SellerSubscriptionStatus;

@Repository
public interface SellerSubscriptionRepository
        extends JpaRepository<SellerSubscription, UUID> {

    List<SellerSubscription> findBySeller_IdOrderByCreatedAtDesc(
            UUID sellerId);

    Optional<SellerSubscription>
    findFirstBySeller_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
            UUID sellerId,
            SellerSubscriptionStatus status,
            Instant currentTime);

    boolean existsBySeller_IdAndStatusAndExpiresAtAfter(
            UUID sellerId,
            SellerSubscriptionStatus status,
            Instant currentTime);

    // Retrieve the seller's most recent subscription awaiting payment.
    Optional<SellerSubscription>
    findFirstBySeller_IdAndStatusOrderByCreatedAtDesc(
            UUID sellerId,
            SellerSubscriptionStatus status);

    List<SellerSubscription> findByStatusAndExpiresAtBefore(
            SellerSubscriptionStatus status,
            Instant currentTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM SellerSubscription s
        WHERE s.id = :subscriptionId
        """)
    Optional<SellerSubscription> findByIdForUpdate(
            @Param("subscriptionId") UUID subscriptionId);
}