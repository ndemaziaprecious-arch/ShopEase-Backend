package com.commerce.backend.review.dto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record ReviewCreateRequestDto(@NotNull @Min(1) @Max(5) Integer rating, @Size(max=120) String title, @Size(max=2000) String comment) { }
