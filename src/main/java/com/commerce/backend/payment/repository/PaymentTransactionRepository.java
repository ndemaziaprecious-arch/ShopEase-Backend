package com.commerce.backend.payment.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.commerce.backend.payment.entity.PaymentStatus;
import com.commerce.backend.payment.entity.PaymentTransaction;

@Repository
public interface PaymentTransactionRepository
        extends JpaRepository<PaymentTransaction, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p FROM PaymentTransaction p
        WHERE p.transactionReference = :reference
        """)
    Optional<PaymentTransaction> findByReferenceForUpdate(
            @Param("reference") String reference
    );

    Optional<PaymentTransaction> findByTransactionReference(
            String transactionReference
    );

    Optional<PaymentTransaction> findByIdempotencyKey(
            String idempotencyKey
    );

    Optional<PaymentTransaction> findFirstBySubscription_IdAndStatusInOrderByCreatedAtDesc(
            UUID subscriptionId,
            List<PaymentStatus> statuses
    );

    List<PaymentTransaction> findBySubscription_IdOrderByCreatedAtDesc(
            UUID subscriptionId
    );

    List<PaymentTransaction> findByStatusInOrderByCreatedAtAsc(
            List<PaymentStatus> statuses
    );

    boolean existsByTransactionReference(String transactionReference);
}