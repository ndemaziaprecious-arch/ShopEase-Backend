package com.commerce.backend.product.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.mapper.ProductMapper;
import com.commerce.backend.product.repository.ProductRepository;

@Service
@Transactional
public class SellerProductReviewService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public SellerProductReviewService(
            ProductRepository productRepository,
            ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDto> getPendingProducts(Pageable pageable) {

        return productRepository
                .findBySellerIdIsNotNullAndStatusOrderByCreatedAtAsc(
                        ProductStatus.PENDING_REVIEW,
                        pageable
                )
                .map(productMapper::toResponse);
    }

    public ProductResponseDto approveProduct(UUID productId) {

        Product product = getPendingSellerProduct(productId);

        product.setStatus(ProductStatus.ACTIVE);

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }
  public ProductResponseDto rejectProduct(
        UUID productId,
        String reason) {

    if (reason == null || reason.isBlank()) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A rejection reason is required."
        );
    }

    String cleanReason = reason.trim();

    if (cleanReason.length() > 1000) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Rejection reason cannot exceed 1000 characters."
        );
    }

    Product product = getPendingSellerProduct(productId);

    product.setStatus(ProductStatus.REJECTED);
    product.setRejectionReason(cleanReason);

    Product savedProduct = productRepository.save(product);

    return productMapper.toResponse(savedProduct);
}

    private Product getPendingSellerProduct(UUID productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        if (product.getSellerId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Seller product not found."
            );
        }

        if (product.getStatus() != ProductStatus.PENDING_REVIEW) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only products awaiting review can be reviewed."
            );
        }

        return product;
    }
}