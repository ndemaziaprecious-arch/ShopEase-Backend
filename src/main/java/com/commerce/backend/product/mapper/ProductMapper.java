package com.commerce.backend.product.mapper;

import org.springframework.stereotype.Component;

import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.entity.Product;

@Component
public class ProductMapper {

    public ProductResponseDto toResponse(Product product) {

        return new ProductResponseDto(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getSku(),
                product.getDescription(),
                product.getPriceXaf(),
                product.getCompareAtPriceXaf(),
                product.getOwnerType(),
                product.getSellerId(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCategory().getSlug(),
                product.getStatus(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getRejectionReason()
        );
    }
}