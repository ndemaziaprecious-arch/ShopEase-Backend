package com.commerce.backend.returns.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity @Table(name="refunds")
public class Refund {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @OneToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="return_request_id", nullable=false, unique=true) private ReturnRequest returnRequest;
    @Column(name="amount_xaf", nullable=false, precision=14, scale=0) private BigDecimal amountXaf;
    @Column(nullable=false, length=30) private String method="MANUAL";
    @Column(nullable=false, length=20) private String status="PENDING_MANUAL";
    @Column(name="provider_reference", length=150) private String providerReference;
    @Column(name="completed_at") private Instant completedAt;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @PrePersist void onCreate(){createdAt=Instant.now();}
    public UUID getId(){return id;} public ReturnRequest getReturnRequest(){return returnRequest;} public void setReturnRequest(ReturnRequest v){returnRequest=v;}
    public BigDecimal getAmountXaf(){return amountXaf;} public void setAmountXaf(BigDecimal v){amountXaf=v;}
    public String getMethod(){return method;} public void setMethod(String v){method=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getProviderReference(){return providerReference;} public void setProviderReference(String v){providerReference=v;}
    public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant v){completedAt=v;}
}
