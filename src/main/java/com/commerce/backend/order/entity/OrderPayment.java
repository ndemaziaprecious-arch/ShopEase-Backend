package com.commerce.backend.order.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "order_payments")
public class OrderPayment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @Column(nullable = false, length = 20) private String method = "MTN_MOMO";
    @Column(name = "amount_xaf", nullable = false, precision = 14, scale = 0) private BigDecimal amountXaf;
    @Column(name = "phone_number", nullable = false, length = 20) private String phoneNumber;
    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100) private String idempotencyKey;
    @Column(name = "transaction_reference", nullable = false, unique = true, length = 150) private String transactionReference;
    @Column(name = "provider_reference", length = 150) private String providerReference;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private OrderPaymentStatus status = OrderPaymentStatus.INITIATED;
    @Column(name = "failure_reason", length = 1000) private String failureReason;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "completed_at") private Instant completedAt;
    @PrePersist void onCreate() { Instant n=Instant.now(); createdAt=n; updatedAt=n; }
    @PreUpdate void onUpdate() { updatedAt=Instant.now(); }
    public UUID getId(){return id;} public CustomerOrder getOrder(){return order;} public void setOrder(CustomerOrder v){order=v;}
    public String getMethod(){return method;} public void setMethod(String v){method=v;}
    public BigDecimal getAmountXaf(){return amountXaf;} public void setAmountXaf(BigDecimal v){amountXaf=v;}
    public String getPhoneNumber(){return phoneNumber;} public void setPhoneNumber(String v){phoneNumber=v;}
    public String getIdempotencyKey(){return idempotencyKey;} public void setIdempotencyKey(String v){idempotencyKey=v;}
    public String getTransactionReference(){return transactionReference;} public void setTransactionReference(String v){transactionReference=v;}
    public String getProviderReference(){return providerReference;} public void setProviderReference(String v){providerReference=v;}
    public OrderPaymentStatus getStatus(){return status;} public void setStatus(OrderPaymentStatus v){status=v;}
    public String getFailureReason(){return failureReason;} public void setFailureReason(String v){failureReason=v;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
    public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant v){completedAt=v;}
}
