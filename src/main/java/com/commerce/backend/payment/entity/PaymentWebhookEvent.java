package com.commerce.backend.payment.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.*;

@Entity
@Table(
    name = "payment_webhook_events",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_provider_event",
            columnNames = {"provider", "provider_event_id"}
        )
    }
)
public class PaymentWebhookEvent {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod provider;

    @Column(
        name = "provider_event_id",
        nullable = false,
        length = 150
    )
    private String providerEventId;

    @Column(name = "transaction_reference", length = 150)
    private String transactionReference;

    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "processing_status",
        nullable = false,
        length = 20
    )
    private WebhookProcessingStatus processingStatus =
            WebhookProcessingStatus.RECEIVED;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(nullable = false)
    private int attempts = 0;

    @PrePersist
    protected void onCreate() {
        receivedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public PaymentMethod getProvider() {
        return provider;
    }

    public void setProvider(PaymentMethod provider) {
        this.provider = provider;
    }

    public String getProviderEventId() {
        return providerEventId;
    }

    public void setProviderEventId(String providerEventId) {
        this.providerEventId = providerEventId;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public Instant getProcessingStartedAt() {
        return processingStartedAt;
    }

    public void setProcessingStartedAt(Instant processingStartedAt) {
        this.processingStartedAt = processingStartedAt;
    }

    public WebhookProcessingStatus getProcessingStatus() {
        return processingStatus;
    }

    public void setProcessingStatus(
            WebhookProcessingStatus processingStatus) {
        this.processingStatus = processingStatus;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }
}