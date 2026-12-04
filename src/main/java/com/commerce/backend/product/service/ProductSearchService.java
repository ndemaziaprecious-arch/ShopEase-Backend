package com.commerce.backend.product.service;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import com.commerce.backend.product.dto.ProductResponseDto;

import com.commerce.backend.product.dto.ProductSearchRequestDto;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.mapper.ProductMapper;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.product.specification.ProductSpecification;

@Service
@Transactional(readOnly = true)
public class ProductSearchService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "name",
            "priceXaf",
            "createdAt"
    );

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public ProductSearchService(
            ProductRepository productRepository,
            ProductMapper productMapper) {

        this.productRepository = productRepository;
        this.productMapper = productMapper;
    }

    public Page<ProductResponseDto> searchProducts(
            ProductSearchRequestDto request) {

        validateSearchRequest(request);

        Sort.Direction direction =
                Sort.Direction.valueOf(
                        request.getSortDirection().toUpperCase()
                );

        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                Sort.by(direction, request.getSortBy())
        );

        Specification<Product> specification =
                ProductSpecification.hasKeyword(request.getKeyword())
                        .and(ProductSpecification.hasCategory(request.getCategoryId()))
                        .and(ProductSpecification.hasMinimumPrice(request.getMinPrice()))
                        .and(ProductSpecification.hasMaximumPrice(request.getMaxPrice()))
                        .and(ProductSpecification.hasStatus(ProductStatus.ACTIVE));

        return productRepository.findAll(specification, pageable)
                .map(productMapper::toResponse);
    }
    public ProductResponseDto getActiveProductById(UUID productId) {

    Product product = productRepository.findById(productId)
            .filter(p -> p.getStatus() == ProductStatus.ACTIVE)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found"
            ));

    return productMapper.toResponse(product);
}
    private void validateSearchRequest(ProductSearchRequestDto request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Search request cannot be empty"
            );
        }

        if (request.getMinPrice() != null
                && request.getMaxPrice() != null
                && request.getMinPrice().compareTo(request.getMaxPrice()) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum price cannot exceed maximum price"
            );
        }

        if (request.getSortBy() == null
                || !ALLOWED_SORT_FIELDS.contains(request.getSortBy())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sorting field. Allowed fields: name, priceXaf, createdAt"
            );
        }

        if (request.getSortDirection() == null
                || (!request.getSortDirection().equalsIgnoreCase("ASC")
                && !request.getSortDirection().equalsIgnoreCase("DESC"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sort direction must be ASC or DESC"
            );
        }
    }
}