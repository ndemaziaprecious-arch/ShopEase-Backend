package com.commerce.backend.order.entity;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "seller_order_fulfillments")
public class SellerOrderFulfillment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @Column(name = "seller_id", nullable = false) private UUID sellerId;
    @Column(nullable = false, length = 20) private String status = "NEW";
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @PrePersist @PreUpdate void touch() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public void setOrder(CustomerOrder v) { order = v; }
    public UUID getSellerId() { return sellerId; }
    public void setSellerId(UUID v) { sellerId = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }
}
