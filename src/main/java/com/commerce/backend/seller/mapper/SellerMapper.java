package com.commerce.backend.seller.mapper;

import org.springframework.stereotype.Component;

import com.commerce.backend.seller.dto.SellerResponseDto;
import com.commerce.backend.seller.entity.Seller;

@Component
public class SellerMapper {

    public SellerResponseDto toDto(Seller seller) {

        return new SellerResponseDto(
                seller.getId(),
                seller.getUser().getId(),
                seller.getUser().getFirstName(),
                seller.getUser().getLastName(),
                seller.getUser().getEmail(),
                seller.getBusinessName(),
                seller.getBusinessEmail(),
                seller.getBusinessPhone(),
                seller.getBusinessRegistrationNumber(),
                seller.getBusinessAddress(),
                seller.getBusinessDescription(),
                seller.getStatus(),
                seller.getReviewedBy() != null
                        ? seller.getReviewedBy().getId()
                        : null,
                seller.getReviewedAt(),
                seller.getRejectionReason(),
                seller.getCreatedAt(),
                seller.getUpdatedAt()
        );
    }
}