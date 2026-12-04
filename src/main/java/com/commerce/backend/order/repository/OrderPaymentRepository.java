package com.commerce.backend.order.repository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.commerce.backend.order.entity.OrderPayment;
import com.commerce.backend.order.entity.OrderPaymentStatus;

public interface OrderPaymentRepository extends JpaRepository<OrderPayment, UUID> {
    Optional<OrderPayment> findByOrder_Id(UUID orderId);
    Optional<OrderPayment> findByIdempotencyKey(String idempotencyKey);
    long countByStatus(OrderPaymentStatus status);
    @Query("select coalesce(sum(p.amountXaf), 0) from OrderPayment p where p.status = :status")
    BigDecimal sumByStatus(@Param("status") OrderPaymentStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from OrderPayment p where p.order.id = :orderId")
    Optional<OrderPayment> findByOrderIdForUpdate(@Param("orderId") UUID orderId);
}
