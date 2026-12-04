package com.commerce.backend.inventory.dto;
import java.time.Instant;
import java.util.UUID;
public record InventoryResponseDto(UUID productId, String productName, int stockOnHand, int reservedQuantity, int availableQuantity, int lowStockThreshold, boolean lowStock, Instant updatedAt) { }
