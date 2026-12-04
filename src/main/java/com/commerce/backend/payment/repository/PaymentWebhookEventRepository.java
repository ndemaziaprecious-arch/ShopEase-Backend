package com.commerce.backend.payment.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.commerce.backend.payment.entity.PaymentMethod;
import com.commerce.backend.payment.entity.PaymentWebhookEvent;
import com.commerce.backend.payment.entity.WebhookProcessingStatus;

@Repository
public interface PaymentWebhookEventRepository
        extends JpaRepository<PaymentWebhookEvent, UUID> {

    Optional<PaymentWebhookEvent> findByProviderAndProviderEventId(
            PaymentMethod provider,
            String providerEventId
    );

    boolean existsByProviderAndProviderEventId(
            PaymentMethod provider,
            String providerEventId
    );

    // Register a webhook event only once.
    @Modifying
    @Query(value = """
        INSERT INTO payment_webhook_events (
            id,
            provider,
            provider_event_id,
            transaction_reference,
            processing_status,
            received_at
        )
        VALUES (
            gen_random_uuid(),
            :provider,
            :eventId,
            :transactionReference,
            'RECEIVED',
            CURRENT_TIMESTAMP
        )
        ON CONFLICT (provider, provider_event_id)
        DO NOTHING
        """, nativeQuery = true)
    int registerEvent(
            @Param("provider") String provider,
            @Param("eventId") String eventId,
            @Param("transactionReference") String transactionReference
    );

    // Update webhook processing status.
    @Modifying
    @Query("""
        UPDATE PaymentWebhookEvent e
        SET e.processingStatus = :status,
            e.processedAt = :processedAt
        WHERE e.provider = :provider
        AND e.providerEventId = :eventId
        """)
    int updateEventStatus(
            @Param("provider") PaymentMethod provider,
            @Param("eventId") String eventId,
            @Param("status") WebhookProcessingStatus status,
            @Param("processedAt") Instant processedAt
    );

    // Claim the oldest event that has not exhausted its attempts.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e FROM PaymentWebhookEvent e
        WHERE e.processingStatus = :status
        AND e.attempts < :maxAttempts
        ORDER BY e.receivedAt ASC
        """)
    List<PaymentWebhookEvent> findNextEventsForUpdate(
            @Param("status") WebhookProcessingStatus status,
            @Param("maxAttempts") int maxAttempts,
            Pageable pageable
    );

    // Recover events abandoned during processing.
    @Modifying
    @Query("""
        UPDATE PaymentWebhookEvent e
        SET e.processingStatus = :received,
            e.processingStartedAt = null,
            e.processedAt = null,
            e.failureReason = :reason
        WHERE e.processingStatus = :processing
        AND e.processingStartedAt < :cutoff
        """)
    int recoverAbandonedEvents(
            @Param("processing") WebhookProcessingStatus processing,
            @Param("received") WebhookProcessingStatus received,
            @Param("reason") String reason,
            @Param("cutoff") Instant cutoff
    );

    // Mark events that have exhausted their attempts as failed.
    @Modifying
    @Query("""
        UPDATE PaymentWebhookEvent e
        SET e.processingStatus = :failed,
            e.processingStartedAt = null,
            e.processedAt = null,
            e.failureReason = :reason
        WHERE e.processingStatus = :received
        AND e.attempts >= :maxAttempts
        """)
    int markExhaustedEvents(
            @Param("received") WebhookProcessingStatus received,
            @Param("failed") WebhookProcessingStatus failed,
            @Param("reason") String reason,
            @Param("maxAttempts") int maxAttempts
    );
}