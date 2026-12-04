package com.commerce.backend.returns.entity;

import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.user.entity.User;
import jakarta.persistence.*;

@Entity @Table(name="return_requests")
public class ReturnRequest {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="order_id", nullable=false) private CustomerOrder order;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="customer_id", nullable=false) private User customer;
    @Column(nullable=false, length=1000) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private ReturnStatus status=ReturnStatus.OPEN;
    @Column(name="admin_note", length=1000) private String adminNote;
    @Column(name="requested_at", nullable=false, updatable=false) private Instant requestedAt;
    @Column(name="reviewed_at") private Instant reviewedAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @PrePersist void onCreate(){Instant n=Instant.now();requestedAt=n;updatedAt=n;}
    @PreUpdate void onUpdate(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public CustomerOrder getOrder(){return order;} public void setOrder(CustomerOrder v){order=v;}
    public User getCustomer(){return customer;} public void setCustomer(User v){customer=v;}
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
    public ReturnStatus getStatus(){return status;} public void setStatus(ReturnStatus v){status=v;}
    public String getAdminNote(){return adminNote;} public void setAdminNote(String v){adminNote=v;}
    public Instant getRequestedAt(){return requestedAt;} public Instant getReviewedAt(){return reviewedAt;} public void setReviewedAt(Instant v){reviewedAt=v;}
}
