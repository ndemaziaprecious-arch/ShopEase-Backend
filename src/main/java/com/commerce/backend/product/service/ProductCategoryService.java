package com.commerce.backend.product.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.product.dto.ProductCategoryRequestDto;
import com.commerce.backend.product.dto.ProductCategoryResponseDto;
import com.commerce.backend.product.entity.ProductCategory;
import com.commerce.backend.product.repository.ProductCategoryRepository;

@Service
@Transactional
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;

    private static final Pattern NON_ALPHANUMERIC =
            Pattern.compile("[^a-z0-9]+");

    public ProductCategoryService(
            ProductCategoryRepository categoryRepository
    ) {
        this.categoryRepository = categoryRepository;
    }

    // CREATE CATEGORY
    public ProductCategoryResponseDto createCategory(
            ProductCategoryRequestDto request
    ) {

        String name = request.getName().trim();

        validateUniqueName(name, null);

        ProductCategory parent = null;

        if (request.getParentCategoryId() != null) {
            parent = getActiveCategory(request.getParentCategoryId());
        }

        ProductCategory category = new ProductCategory();

        category.setName(name);
        category.setDescription(normalizeDescription(request.getDescription()));
        category.setParentCategory(parent);
        category.setSlug(generateUniqueSlug(name, null));

        ProductCategory savedCategory =
                categoryRepository.save(category);

        return mapToResponse(savedCategory);
    }

    // UPDATE CATEGORY
    public ProductCategoryResponseDto updateCategory(
            UUID categoryId,
            ProductCategoryRequestDto request
    ) {

        ProductCategory category = findCategory(categoryId);

        String name = request.getName().trim();

        validateUniqueName(name, categoryId);

        ProductCategory parent = null;

        if (request.getParentCategoryId() != null) {

            parent = getActiveCategory(request.getParentCategoryId());

            validateParentRelationship(category, parent);
        }

        // Only regenerate the slug when the name actually changes.
        if (!category.getName().equalsIgnoreCase(name)) {
            category.setSlug(generateUniqueSlug(name, categoryId));
        }

        category.setName(name);
        category.setDescription(normalizeDescription(request.getDescription()));
        category.setParentCategory(parent);

        ProductCategory updatedCategory =
                categoryRepository.save(category);

        return mapToResponse(updatedCategory);
    }

    // GET CATEGORY BY ID
    @Transactional(readOnly = true)
    public ProductCategoryResponseDto getCategoryById(UUID categoryId) {

        ProductCategory category = findCategory(categoryId);

        return mapToResponse(category);
    }

    // GET ALL ACTIVE CATEGORIES
    @Transactional(readOnly = true)
    public List<ProductCategoryResponseDto> getActiveCategories() {

        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET ACTIVE PARENT CATEGORIES
    @Transactional(readOnly = true)
    public List<ProductCategoryResponseDto> getActiveParentCategories() {

        return categoryRepository
                .findByParentCategoryIsNullAndActiveTrueOrderByNameAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET ACTIVE SUBCATEGORIES
    @Transactional(readOnly = true)
    public List<ProductCategoryResponseDto> getActiveSubcategories(
            UUID parentCategoryId
    ) {

        ProductCategory parent = getActiveCategory(parentCategoryId);

        return categoryRepository
                .findByParentCategory_IdAndActiveTrueOrderByNameAsc(parent.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // DEACTIVATE CATEGORY
    public void deactivateCategory(UUID categoryId) {

        ProductCategory category = findCategory(categoryId);

        if (!category.isActive()) {
            return;
        }

        if (categoryRepository.existsByParentCategory_Id(categoryId)) {
            throw new IllegalStateException(
                    "This category has subcategories. "
                    + "Deactivate or reassign them before deactivating this category."
            );
        }

        category.setActive(false);

        categoryRepository.save(category);
    }

    // ACTIVATE CATEGORY
    public ProductCategoryResponseDto activateCategory(UUID categoryId) {

        ProductCategory category = findCategory(categoryId);

        if (category.isActive()) {
            return mapToResponse(category);
        }

        ProductCategory parent = category.getParentCategory();

        if (parent != null && !parent.isActive()) {
            throw new IllegalStateException(
                    "You must activate the parent category first."
            );
        }

        category.setActive(true);

        ProductCategory activatedCategory =
                categoryRepository.save(category);

        return mapToResponse(activatedCategory);
    }

    // FIND CATEGORY
    private ProductCategory findCategory(UUID categoryId) {

        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Category not found: " + categoryId
                ));
    }

    // FIND ACTIVE CATEGORY
    private ProductCategory getActiveCategory(UUID categoryId) {

        ProductCategory category = findCategory(categoryId);

        if (!category.isActive()) {
            throw new IllegalStateException(
                    "The selected parent category is inactive."
            );
        }

        return category;
    }

    // CHECK DUPLICATE CATEGORY NAME
    private void validateUniqueName(String name, UUID currentCategoryId) {

        categoryRepository.findByNameIgnoreCase(name)
                .ifPresent(existingCategory -> {

                    if (currentCategoryId == null
                            || !existingCategory.getId().equals(currentCategoryId)) {

                        throw new IllegalArgumentException(
                                "A category with this name already exists."
                        );
                    }
                });
    }

    // GENERATE UNIQUE SLUG
    private String generateUniqueSlug(
            String name,
            UUID currentCategoryId
    ) {

        String baseSlug = createSlug(name);

        String slug = baseSlug;

        int counter = 2;

        while (true) {

            var existingCategory =
                    categoryRepository.findBySlugIgnoreCase(slug);

            if (existingCategory.isEmpty()) {
                return slug;
            }

            if (currentCategoryId != null
                    && existingCategory.get().getId().equals(currentCategoryId)) {
                return slug;
            }

            slug = baseSlug + "-" + counter;

            counter++;
        }
    }

    // CONVERT CATEGORY NAME TO SLUG
    private String createSlug(String name) {

        String normalized = Normalizer.normalize(
                name,
                Normalizer.Form.NFD
        );

        normalized = normalized.replaceAll("\\p{M}", "");

        String slug = NON_ALPHANUMERIC
                .matcher(normalized.toLowerCase(Locale.ROOT))
                .replaceAll("-");

        slug = slug.replaceAll("^-|-$", "");

        return slug.isBlank() ? "category" : slug;
    }

    // VALIDATE PARENT RELATIONSHIP
    private void validateParentRelationship(
            ProductCategory category,
            ProductCategory newParent
    ) {

        ProductCategory current = newParent;

        while (current != null) {

            if (current.getId().equals(category.getId())) {

                throw new IllegalArgumentException(
                        "A category cannot be its own parent or descendant."
                );
            }

            current = current.getParentCategory();
        }
    }

    // NORMALIZE DESCRIPTION
    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    // MAP ENTITY TO RESPONSE DTO
    private ProductCategoryResponseDto mapToResponse(
            ProductCategory category
    ) {

        ProductCategory parent = category.getParentCategory();

        return new ProductCategoryResponseDto(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                parent != null ? parent.getId() : null,
                parent != null ? parent.getName() : null,
                category.isActive(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}