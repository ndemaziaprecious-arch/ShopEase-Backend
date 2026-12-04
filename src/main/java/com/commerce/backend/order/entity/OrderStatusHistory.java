package com.commerce.backend.order.entity;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;
    @Enumerated(EnumType.STRING) @Column(name = "previous_status", length = 30)
    private OrderStatus previousStatus;
    @Enumerated(EnumType.STRING) @Column(name = "new_status", nullable = false, length = 30)
    private OrderStatus newStatus;
    @Column(length = 1000) private String note;
    @Column(name = "changed_by") private UUID changedBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
    public OrderStatusHistory() { }
    public OrderStatusHistory(CustomerOrder o, OrderStatus from, OrderStatus to, String note, UUID changedBy) {
        this.order = o; this.previousStatus = from; this.newStatus = to; this.note = note; this.changedBy = changedBy;
    }
    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public OrderStatus getPreviousStatus() { return previousStatus; }
    public OrderStatus getNewStatus() { return newStatus; }
    public String getNote() { return note; }
    public UUID getChangedBy() { return changedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
