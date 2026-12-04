package com.commerce.backend.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.product.entity.ProductImage;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, UUID> {

    List<ProductImage> findByProduct_IdOrderByDisplayOrderAsc(UUID productId);

    Optional<ProductImage> findByIdAndProduct_Id(UUID imageId, UUID productId);

    Optional<ProductImage> findByProduct_IdAndPrimaryTrue(UUID productId);

    long countByProduct_Id(UUID productId);

    boolean existsByProduct_IdAndPrimaryTrue(UUID productId);

    void deleteByProduct_Id(UUID productId);
}