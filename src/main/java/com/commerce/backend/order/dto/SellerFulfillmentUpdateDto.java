package com.commerce.backend.order.dto;
import jakarta.validation.constraints.Pattern;
public record SellerFulfillmentUpdateDto(@Pattern(regexp="PROCESSING|READY_FOR_PICKUP") String status) { }
