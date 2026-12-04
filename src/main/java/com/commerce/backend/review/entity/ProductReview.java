package com.commerce.backend.review.entity;

import java.time.Instant;
import java.util.UUID;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.user.entity.User;
import jakarta.persistence.*;

@Entity @Table(name="product_reviews", uniqueConstraints=@UniqueConstraint(name="uq_review_customer_product", columnNames={"customer_id","product_id"}))
public class ProductReview {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="product_id", nullable=false) private Product product;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="customer_id", nullable=false) private User customer;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="order_id", nullable=false) private CustomerOrder order;
    @Column(nullable=false) private short rating;
    @Column(length=120) private String title;
    @Column(length=2000) private String comment;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=15) private ReviewStatus status=ReviewStatus.PENDING;
    @Column(name="admin_note", length=1000) private String adminNote;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @PrePersist void onCreate(){Instant n=Instant.now();createdAt=n;updatedAt=n;}
    @PreUpdate void onUpdate(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public Product getProduct(){return product;} public void setProduct(Product v){product=v;}
    public User getCustomer(){return customer;} public void setCustomer(User v){customer=v;}
    public CustomerOrder getOrder(){return order;} public void setOrder(CustomerOrder v){order=v;}
    public short getRating(){return rating;} public void setRating(short v){rating=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getComment(){return comment;} public void setComment(String v){comment=v;}
    public ReviewStatus getStatus(){return status;} public void setStatus(ReviewStatus v){status=v;}
    public String getAdminNote(){return adminNote;} public void setAdminNote(String v){adminNote=v;}
    public Instant getCreatedAt(){return createdAt;}
}
