package com.commerce.backend.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.commerce.backend.product.entity.ProductCategory;

@Repository
public interface ProductCategoryRepository
        extends JpaRepository<ProductCategory, UUID> {

    // Find category using its slug
    Optional<ProductCategory> findBySlugIgnoreCase(String slug);

    // Check whether a slug already exists
    boolean existsBySlugIgnoreCase(String slug);

    // Find category using its name
    Optional<ProductCategory> findByNameIgnoreCase(String name);

    // Check whether a category name already exists
    boolean existsByNameIgnoreCase(String name);

    // Retrieve all active categories
    List<ProductCategory> findByActiveTrueOrderByNameAsc();

    // Retrieve active parent categories
    List<ProductCategory> findByParentCategoryIsNullAndActiveTrueOrderByNameAsc();

    // Retrieve active subcategories of a particular category
    List<ProductCategory> findByParentCategory_IdAndActiveTrueOrderByNameAsc(
            UUID parentCategoryId
    );

    // Check whether a category has subcategories
    boolean existsByParentCategory_Id(UUID parentCategoryId);
}