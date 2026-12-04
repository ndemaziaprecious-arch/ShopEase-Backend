package com.commerce.backend.order.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.commerce.backend.user.entity.User;
import jakarta.persistence.*;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_number", nullable = false, unique = true, length = 40)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private OrderPaymentMethod paymentMethod;

    @Column(name = "subtotal_xaf", nullable = false, precision = 14, scale = 0)
    private BigDecimal subtotalXaf;

    @Column(name = "shipping_fee_xaf", nullable = false, precision = 14, scale = 0)
    private BigDecimal shippingFeeXaf;

    @Column(name = "total_xaf", nullable = false, precision = 14, scale = 0)
    private BigDecimal totalXaf;

    @Column(name = "recipient_name", nullable = false, length = 150)
    private String recipientName;
    @Column(name = "recipient_phone", nullable = false, length = 20)
    private String recipientPhone;
    @Column(name = "address_line1", nullable = false, length = 250)
    private String addressLine1;
    @Column(name = "address_line2", length = 250)
    private String addressLine2;
    @Column(nullable = false, length = 100)
    private String city;
    @Column(nullable = false, length = 100)
    private String region;
    @Column(nullable = false, length = 100)
    private String country = "Cameroon";
    @Column(name = "delivery_note", length = 1000)
    private String deliveryNote;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CustomerOrderItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public void addItem(CustomerOrderItem item) { items.add(item); item.setOrder(this); }
    public UUID getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String v) { orderNumber = v; }
    public User getCustomer() { return customer; }
    public void setCustomer(User v) { customer = v; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus v) { status = v; }
    public OrderPaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(OrderPaymentMethod v) { paymentMethod = v; }
    public BigDecimal getSubtotalXaf() { return subtotalXaf; }
    public void setSubtotalXaf(BigDecimal v) { subtotalXaf = v; }
    public BigDecimal getShippingFeeXaf() { return shippingFeeXaf; }
    public void setShippingFeeXaf(BigDecimal v) { shippingFeeXaf = v; }
    public BigDecimal getTotalXaf() { return totalXaf; }
    public void setTotalXaf(BigDecimal v) { totalXaf = v; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String v) { recipientName = v; }
    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String v) { recipientPhone = v; }
    public String getAddressLine1() { return addressLine1; }
    public void setAddressLine1(String v) { addressLine1 = v; }
    public String getAddressLine2() { return addressLine2; }
    public void setAddressLine2(String v) { addressLine2 = v; }
    public String getCity() { return city; }
    public void setCity(String v) { city = v; }
    public String getRegion() { return region; }
    public void setRegion(String v) { region = v; }
    public String getCountry() { return country; }
    public void setCountry(String v) { country = v; }
    public String getDeliveryNote() { return deliveryNote; }
    public void setDeliveryNote(String v) { deliveryNote = v; }
    public List<CustomerOrderItem> getItems() { return items; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
