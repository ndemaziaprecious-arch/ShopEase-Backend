package com.commerce.backend.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductOwnerType;
import com.commerce.backend.product.entity.ProductStatus;

@Repository
public interface ProductRepository extends
        JpaRepository<Product, UUID>,
        JpaSpecificationExecutor<Product> {

    Page<Product> findBySellerIdIsNotNullAndStatusOrderByCreatedAtAsc(
            ProductStatus status,
            Pageable pageable
    );

    boolean existsBySellerIdIsNullAndSkuIgnoreCaseAndIdNot(
            String sku,
            UUID productId
    );

    boolean existsBySlugAndIdNot(String slug, UUID productId);

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySellerIdAndSkuIgnoreCase(
            UUID sellerId,
            String sku
    );

    boolean existsBySellerIdIsNullAndSkuIgnoreCase(String sku);

    Page<Product> findBySellerIdOrderByCreatedAtDesc(
            UUID sellerId,
            Pageable pageable
    );

    Page<Product> findBySellerIdAndStatusOrderByCreatedAtDesc(
            UUID sellerId,
            ProductStatus status,
            Pageable pageable
    );

    Page<Product> findByOwnerTypeOrderByCreatedAtDesc(
            ProductOwnerType ownerType,
            Pageable pageable
    );

    // All ShopEase-owned products, excluding seller products.
    Page<Product> findByOwnerTypeAndSellerIdIsNullOrderByCreatedAtDesc(
            ProductOwnerType ownerType,
            Pageable pageable
    );

    Page<Product> findByStatusOrderByCreatedAtDesc(
            ProductStatus status,
            Pageable pageable
    );

    Page<Product> findByCategory_IdAndStatusOrderByCreatedAtDesc(
            UUID categoryId,
            ProductStatus status,
            Pageable pageable
    );

    Page<Product> findByOwnerTypeAndStatusOrderByCreatedAtDesc(
            ProductOwnerType ownerType,
            ProductStatus status,
            Pageable pageable
    );

    Page<Product> findByStatusOrderByCreatedAtAsc(
            ProductStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Product p
            WHERE p.id = :productId
            """)
    Optional<Product> findByIdForUpdate(
            @Param("productId") UUID productId
    );

    List<Product> findBySellerId(UUID sellerId);

    long countBySellerId(UUID sellerId);

    long countBySellerIdAndStatus(
            UUID sellerId,
            ProductStatus status
    );

    long countByStatus(ProductStatus status);
}