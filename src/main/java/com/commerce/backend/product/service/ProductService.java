package com.commerce.backend.product.service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.product.dto.ProductCreateRequestDto;
import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.dto.ProductUpdateRequestDto;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductCategory;
import com.commerce.backend.product.entity.ProductOwnerType;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.mapper.ProductMapper;
import com.commerce.backend.product.repository.ProductCategoryRepository;
import com.commerce.backend.product.repository.ProductRepository;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    public ProductService(
            ProductRepository productRepository,
            ProductCategoryRepository categoryRepository,
            ProductMapper productMapper) {

        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productMapper = productMapper;
    }

    /**
     * Retrieves all ShopEase-owned products,
     * regardless of their status.
     */
    @Transactional(readOnly = true)
    public Page<ProductResponseDto> getShopEaseProducts(
            Pageable pageable) {

        return productRepository
                .findByOwnerTypeAndSellerIdIsNullOrderByCreatedAtDesc(
                        ProductOwnerType.SHOP_EASE,
                        pageable
                )
                .map(productMapper::toResponse);
    }

    /**
     * Creates a product owned by ShopEase.
     * Newly created products start as DRAFT.
     */
    public ProductResponseDto createShopEaseProduct(
            ProductCreateRequestDto request) {

        validateProductPrices(
                request.getPriceXaf(),
                request.getCompareAtPriceXaf()
        );

        String sku = request.getSku().trim();

        if (productRepository.existsBySellerIdIsNullAndSkuIgnoreCase(sku)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A ShopEase product with this SKU already exists"
            );
        }

        ProductCategory category = findActiveCategory(
                request.getCategoryId()
        );

        Product product = new Product();

        product.setOwnerType(ProductOwnerType.SHOP_EASE);
        product.setSellerId(null);
        product.setCategory(category);
        product.setName(request.getName().trim());
        product.setSlug(generateUniqueSlug(request.getName(), null));
        product.setSku(sku);
        product.setDescription(request.getDescription());
        product.setPriceXaf(request.getPriceXaf());
        product.setCompareAtPriceXaf(request.getCompareAtPriceXaf());
        product.setStatus(ProductStatus.DRAFT);

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    /**
     * Updates an existing ShopEase-owned product.
     */
    public ProductResponseDto updateShopEaseProduct(
            UUID productId,
            ProductUpdateRequestDto request) {

        Product product = findShopEaseProduct(productId);

        validateProductPrices(
                request.getPriceXaf(),
                request.getCompareAtPriceXaf()
        );

        String sku = request.getSku().trim();

        if (productRepository.existsBySellerIdIsNullAndSkuIgnoreCaseAndIdNot(
                sku,
                productId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another ShopEase product already uses this SKU"
            );
        }

        ProductCategory category = findActiveCategory(
                request.getCategoryId()
        );

        String newName = request.getName().trim();

        boolean nameChanged = !product.getName().equals(newName);

        product.setName(newName);

        if (nameChanged) {
            product.setSlug(
                    generateUniqueSlug(newName, productId)
            );
        }

        product.setSku(sku);
        product.setDescription(request.getDescription());
        product.setCategory(category);
        product.setPriceXaf(request.getPriceXaf());
        product.setCompareAtPriceXaf(request.getCompareAtPriceXaf());

        Product updatedProduct = productRepository.save(product);

        return productMapper.toResponse(updatedProduct);
    }

    /**
     * Activates a ShopEase-owned product.
     */
    public ProductResponseDto activateShopEaseProduct(UUID productId) {

        Product product = findShopEaseProduct(productId);

        if (product.getStatus() != ProductStatus.DRAFT
                && product.getStatus() != ProductStatus.ARCHIVED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only draft or archived products can be activated"
            );
        }

        product.setStatus(ProductStatus.ACTIVE);

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    /**
     * Archives a ShopEase-owned product.
     */
    public ProductResponseDto archiveShopEaseProduct(UUID productId) {

        Product product = findShopEaseProduct(productId);

        if (product.getStatus() != ProductStatus.ACTIVE
                && product.getStatus() != ProductStatus.DRAFT) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active or draft products can be archived"
            );
        }

        product.setStatus(ProductStatus.ARCHIVED);

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    /**
     * Retrieves a product and verifies ShopEase ownership.
     */
    private Product findShopEaseProduct(UUID productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        if (product.getOwnerType() != ProductOwnerType.SHOP_EASE
                || product.getSellerId() != null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This operation is restricted to ShopEase-owned products"
            );
        }

        return product;
    }

    /**
     * Retrieves an active product category.
     */
    private ProductCategory findActiveCategory(UUID categoryId) {

        return categoryRepository.findById(categoryId)
                .filter(ProductCategory::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Product category does not exist or is inactive"
                ));
    }

    /**
     * Validates product prices.
     */
    private void validateProductPrices(
            BigDecimal price,
            BigDecimal compareAtPrice) {

        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product price must be greater than zero"
            );
        }

        if (compareAtPrice != null
                && compareAtPrice.compareTo(price) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Compare-at price cannot be lower than the product price"
            );
        }
    }

    /**
     * Generates a unique product slug.
     */
    private String generateUniqueSlug(
            String productName,
            UUID currentProductId) {

        String normalized = Normalizer.normalize(
                productName,
                Normalizer.Form.NFD
        );

        String baseSlug = normalized
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        if (baseSlug.isBlank()) {
            baseSlug = "product";
        }

        String slug = baseSlug;
        int counter = 2;

        while (currentProductId == null
                ? productRepository.existsBySlug(slug)
                : productRepository.existsBySlugAndIdNot(
                        slug,
                        currentProductId
                )) {

            slug = baseSlug + "-" + counter;
            counter++;
        }

        return slug;
    }
}