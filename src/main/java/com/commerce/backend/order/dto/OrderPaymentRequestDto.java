package com.commerce.backend.order.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
public record OrderPaymentRequestDto(@NotBlank @Pattern(regexp="^\\+?[1-9][0-9]{7,14}$", message="Enter a valid international phone number.") String phoneNumber) { }
