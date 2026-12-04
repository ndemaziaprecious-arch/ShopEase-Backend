package com.commerce.backend.product.specification;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductStatus;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> hasKeyword(String keyword) {

        return (root, query, criteriaBuilder) -> {

            if (keyword == null || keyword.isBlank()) {
                return criteriaBuilder.conjunction();
            }

            String searchTerm = "%" + keyword.trim().toLowerCase() + "%";

            return criteriaBuilder.or(
                    criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("name")),
                            searchTerm
                    ),
                    criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("description")),
                            searchTerm
                    ),
                    criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("sku")),
                            searchTerm
                    )
            );
        };
    }

    public static Specification<Product> hasCategory(UUID categoryId) {

        return (root, query, criteriaBuilder) -> {

            if (categoryId == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.equal(
                    root.get("category").get("id"),
                    categoryId
            );
        };
    }

    public static Specification<Product> hasMinimumPrice(BigDecimal minPrice) {

        return (root, query, criteriaBuilder) -> {

            if (minPrice == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.greaterThanOrEqualTo(
                    root.get("priceXaf"),
                    minPrice
            );
        };
    }

    public static Specification<Product> hasMaximumPrice(BigDecimal maxPrice) {

        return (root, query, criteriaBuilder) -> {

            if (maxPrice == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.lessThanOrEqualTo(
                    root.get("priceXaf"),
                    maxPrice
            );
        };
    }

    public static Specification<Product> hasStatus(ProductStatus status) {

        return (root, query, criteriaBuilder) -> {

            if (status == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.equal(
                    root.get("status"),
                    status
            );
        };
    }

    public static Specification<Product> hasOwnerType(
            com.commerce.backend.product.entity.ProductOwnerType ownerType) {

        return (root, query, criteriaBuilder) -> {

            if (ownerType == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.equal(
                    root.get("ownerType"),
                    ownerType
            );
        };
    }
}