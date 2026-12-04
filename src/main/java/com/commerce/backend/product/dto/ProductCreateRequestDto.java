package com.commerce.backend.product.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductCreateRequestDto {

    @NotBlank(message = "Product name is required")
    @Size(max = 200, message = "Product name cannot exceed 200 characters")
    private String name;

    @NotNull(message = "Category is required")
    private UUID categoryId;

    @NotBlank(message = "SKU is required")
    @Size(max = 100, message = "SKU cannot exceed 100 characters")
    private String sku;

    @Size(max = 10000, message = "Description cannot exceed 10000 characters")
    private String description;

    @NotNull(message = "Product price is required")
    @DecimalMin(value = "1", message = "Product price must be greater than zero")
    @Digits(integer = 12, fraction = 0, message = "Price must be a whole XAF amount")
    private BigDecimal priceXaf;

    @DecimalMin(value = "1", message = "Compare-at price must be greater than zero")
    @Digits(integer = 12, fraction = 0, message = "Compare-at price must be a whole XAF amount")
    private BigDecimal compareAtPriceXaf;

    public ProductCreateRequestDto() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPriceXaf() {
        return priceXaf;
    }

    public void setPriceXaf(BigDecimal priceXaf) {
        this.priceXaf = priceXaf;
    }

    public BigDecimal getCompareAtPriceXaf() {
        return compareAtPriceXaf;
    }

    public void setCompareAtPriceXaf(BigDecimal compareAtPriceXaf) {
        this.compareAtPriceXaf = compareAtPriceXaf;
    }
}