package com.commerce.backend.inventory.dto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
public record InventoryUpdateRequestDto(@NotNull @Min(0) Integer stockOnHand, @NotNull @Min(0) Integer lowStockThreshold) { }
