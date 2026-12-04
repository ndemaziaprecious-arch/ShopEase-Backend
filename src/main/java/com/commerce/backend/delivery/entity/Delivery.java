package com.commerce.backend.delivery.entity;

import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.order.entity.CustomerOrder;
import jakarta.persistence.*;

@Entity @Table(name="deliveries")
public class Delivery {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @OneToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="order_id", nullable=false, unique=true) private CustomerOrder order;
    @Column(length=120) private String carrier;
    @Column(name="tracking_code", length=120, unique=true) private String trackingCode;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private DeliveryStatus status=DeliveryStatus.PREPARING;
    @Column(name="dispatched_at") private Instant dispatchedAt;
    @Column(name="delivered_at") private Instant deliveredAt;
    @Column(name="delivery_note", length=1000) private String deliveryNote;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @PrePersist void onCreate(){Instant n=Instant.now();createdAt=n;updatedAt=n;}
    @PreUpdate void onUpdate(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public CustomerOrder getOrder(){return order;} public void setOrder(CustomerOrder v){order=v;}
    public String getCarrier(){return carrier;} public void setCarrier(String v){carrier=v;}
    public String getTrackingCode(){return trackingCode;} public void setTrackingCode(String v){trackingCode=v;}
    public DeliveryStatus getStatus(){return status;} public void setStatus(DeliveryStatus v){status=v;}
    public Instant getDispatchedAt(){return dispatchedAt;} public void setDispatchedAt(Instant v){dispatchedAt=v;}
    public Instant getDeliveredAt(){return deliveredAt;} public void setDeliveredAt(Instant v){deliveredAt=v;}
    public String getDeliveryNote(){return deliveryNote;} public void setDeliveryNote(String v){deliveryNote=v;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
