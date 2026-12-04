package com.commerce.backend.order.entity;

import java.math.BigDecimal;
import java.util.UUID;

import com.commerce.backend.product.entity.Product;
import jakarta.persistence.*;

@Entity
@Table(name = "customer_order_items")
public class CustomerOrderItem {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;
    @Column(name = "seller_id")
    private UUID sellerId;
    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;
    @Column(name = "product_sku", nullable = false, length = 100)
    private String productSku;
    @Column(name = "unit_price_xaf", nullable = false, precision = 12, scale = 0)
    private BigDecimal unitPriceXaf;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "line_total_xaf", nullable = false, precision = 14, scale = 0)
    private BigDecimal lineTotalXaf;
    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public void setOrder(CustomerOrder v) { order = v; }
    public Product getProduct() { return product; }
    public void setProduct(Product v) { product = v; }
    public UUID getSellerId() { return sellerId; }
    public void setSellerId(UUID v) { sellerId = v; }
    public String getProductName() { return productName; }
    public void setProductName(String v) { productName = v; }
    public String getProductSku() { return productSku; }
    public void setProductSku(String v) { productSku = v; }
    public BigDecimal getUnitPriceXaf() { return unitPriceXaf; }
    public void setUnitPriceXaf(BigDecimal v) { unitPriceXaf = v; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int v) { quantity = v; }
    public BigDecimal getLineTotalXaf() { return lineTotalXaf; }
    public void setLineTotalXaf(BigDecimal v) { lineTotalXaf = v; }
}
