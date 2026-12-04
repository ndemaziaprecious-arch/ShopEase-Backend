package com.commerce.backend.payment.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import com.commerce.backend.payment.entity.PaymentOutbox;
import com.commerce.backend.payment.entity.PaymentOutboxStatus;

@Repository
public interface PaymentOutboxRepository
        extends JpaRepository<PaymentOutbox, UUID> {

    boolean existsByPayment_Id(UUID paymentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT o
            FROM PaymentOutbox o
            WHERE o.status = :status
            AND o.nextAttemptAt <= CURRENT_TIMESTAMP
            ORDER BY o.createdAt ASC
            """)
    java.util.List<PaymentOutbox> findPendingForUpdate(
            @Param("status") PaymentOutboxStatus status,
            Pageable pageable
    );

    Optional<PaymentOutbox> findByPayment_Id(UUID paymentId);

    @Modifying
@Query(value = """
        UPDATE payment_outbox
        SET status = 'FAILED',
            locked_at = NULL,
            last_error = 'Processing interrupted. Provider reconciliation required.',
            updated_at = CURRENT_TIMESTAMP
        WHERE status = 'PROCESSING'
          AND locked_at < :cutoff
        """, nativeQuery = true)
int markAbandonedTasks(
        @Param("cutoff") Instant cutoff
);
}