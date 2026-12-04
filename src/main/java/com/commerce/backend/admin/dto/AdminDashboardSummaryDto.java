package com.commerce.backend.admin.dto;
import java.math.BigDecimal;
public record AdminDashboardSummaryDto(long totalUsers, long totalSellers, long approvedSellers, long totalProducts, long activeProducts, long pendingProducts, long totalOrders, long pendingPaymentOrders, long confirmedOrders, long deliveredOrders, long openReturns, long pendingReviews, BigDecimal successfulOrderPaymentTotalXaf) { }
