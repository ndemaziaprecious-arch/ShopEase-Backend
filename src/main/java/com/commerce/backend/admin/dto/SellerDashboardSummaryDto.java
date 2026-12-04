package com.commerce.backend.admin.dto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record SellerDashboardSummaryDto(UUID sellerId, String businessName, Instant subscriptionExpiresAt, long totalProducts, long activeProducts, long pendingReviewProducts, long confirmedOrders, long processingOrders, long shippedOrders, long deliveredOrders, BigDecimal deliveredSalesXaf) { }
