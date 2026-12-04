package com.commerce.backend.product.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;
import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.product.dto.ProductCreateRequestDto;
import com.commerce.backend.product.dto.ProductUpdateRequestDto;
import com.commerce.backend.product.dto.ProductResponseDto;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductOwnerType;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.mapper.ProductMapper;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.product.repository.ProductCategoryRepository;
import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.entity.SellerSubscription;
import com.commerce.backend.seller.entity.SellerSubscriptionStatus;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.seller.repository.SellerSubscriptionRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@Service
@Transactional
public class SellerProductService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    private final SellerRepository sellerRepository;
    private final SellerSubscriptionRepository subscriptionRepository;
    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    public SellerProductService(
            SellerRepository sellerRepository,
            SellerSubscriptionRepository subscriptionRepository,
            ProductRepository productRepository,
            ProductCategoryRepository categoryRepository,
            ProductMapper productMapper) {

        this.sellerRepository = sellerRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productMapper = productMapper;
    }

    /*
     * Normalizes the requested page number.
     * Negative page numbers become page 0.
     */
    private int normalizePage(int page) {
        return Math.max(page, 0);
    }

    /*
     * Normalizes the requested page size.
     * Values below 1 use the default size.
     * Values above 50 are limited to 50.
     */
    private int normalizeSize(int size) {

        if (size < 1) {
            return DEFAULT_PAGE_SIZE;
        }

        return Math.min(size, MAX_PAGE_SIZE);
    }

    /**
     * Returns products belonging only to the authenticated seller.
     */
    @Transactional(readOnly = true)
    public Page<ProductResponseDto> getMyProducts(
            int page,
            int size) {

        Seller seller = getAuthenticatedSeller();

        int safePage = normalizePage(page);
        int safeSize = normalizeSize(size);

        return productRepository
                .findBySellerIdOrderByCreatedAtDesc(
                        seller.getId(),
                        PageRequest.of(safePage, safeSize)
                )
                .map(productMapper::toResponse);
    }

    /**
     * Returns the authenticated seller's products filtered by status.
     */
    @Transactional(readOnly = true)
    public Page<ProductResponseDto> getMyProductsByStatus(
            ProductStatus status,
            int page,
            int size) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Product status is required."
            );
        }

        Seller seller = getAuthenticatedSeller();

        int safePage = normalizePage(page);
        int safeSize = normalizeSize(size);

        return productRepository
                .findBySellerIdAndStatusOrderByCreatedAtDesc(
                        seller.getId(),
                        status,
                        PageRequest.of(safePage, safeSize)
                )
                .map(productMapper::toResponse);
    }

    /**
     * Creates a product owned by the authenticated seller.
     */
    public ProductResponseDto createProduct(
            ProductCreateRequestDto request) {

        Seller seller = getAuthenticatedSeller();

        seller = sellerRepository.findByIdForUpdate(seller.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller account not found."
                ));

        SellerSubscription subscription =
                getActiveSubscription(seller);

        validateProductPrices(
                request.getPriceXaf(),
                request.getCompareAtPriceXaf()
        );

        Integer productLimit =
                subscription.getPlan().getProductLimit();

        long currentProductCount =
                productRepository.countBySellerId(seller.getId());

        if (productLimit != null
                && currentProductCount >= productLimit) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your subscription product limit has been reached."
            );
        }

        var category = categoryRepository.findById(
                request.getCategoryId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product category not found."
        ));

        if (!category.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This product category is not active."
            );
        }

        if (productRepository.existsBySellerIdAndSkuIgnoreCase(
                seller.getId(),
                request.getSku().trim())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You already have a product with this SKU."
            );
        }

        Product product = new Product();

        product.setOwnerType(ProductOwnerType.SELLER);
        product.setSellerId(seller.getId());
        product.setCategory(category);
        product.setName(request.getName().trim());
        product.setSlug(generateUniqueSlug(request.getName()));
        product.setSku(request.getSku().trim());
        product.setDescription(request.getDescription());
        product.setPriceXaf(request.getPriceXaf());
        product.setCompareAtPriceXaf(
                request.getCompareAtPriceXaf()
        );

        // Sellers cannot approve their own products.
        product.setStatus(ProductStatus.PENDING_REVIEW);

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    /**
     * Updates a product only if it belongs to the authenticated seller.
     */
    public ProductResponseDto updateProduct(
            UUID productId,
            ProductUpdateRequestDto request) {

        Seller seller = getAuthenticatedSeller();

        getActiveSubscription(seller);

        Product product = getOwnedProduct(
                productId,
                seller.getId()
        );

        validateProductPrices(
                request.getPriceXaf(),
                request.getCompareAtPriceXaf()
        );

        var category = categoryRepository.findById(
                request.getCategoryId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product category not found."
        ));

        if (!category.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This product category is not active."
            );
        }

        String newSku = request.getSku().trim();

        if (!product.getSku().equalsIgnoreCase(newSku)
                && productRepository.existsBySellerIdAndSkuIgnoreCase(
                        seller.getId(),
                        newSku)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You already have a product with this SKU."
            );
        }

        product.setName(request.getName().trim());

        product.setSlug(
                generateUniqueSlug(request.getName(), productId)
        );

        product.setSku(newSku);
        product.setDescription(request.getDescription());
        product.setCategory(category);
        product.setPriceXaf(request.getPriceXaf());
        product.setCompareAtPriceXaf(
                request.getCompareAtPriceXaf()
        );

        // An edit never grants approval.
        if (product.getStatus() == ProductStatus.ACTIVE) {
            product.setStatus(ProductStatus.PENDING_REVIEW);
        }

        return productMapper.toResponse(product);
    }

    /**
     * Returns a seller's own product.
     */
    @Transactional(readOnly = true)
    public ProductResponseDto getProduct(UUID productId) {

        Seller seller = getAuthenticatedSeller();

        getActiveSubscription(seller);

        return productMapper.toResponse(
                getOwnedProduct(productId, seller.getId())
        );
    }

    /**
     * Archives a seller-owned product.
     */
    public void archiveProduct(UUID productId) {

        Seller seller = getAuthenticatedSeller();

        getActiveSubscription(seller);

        Product product = getOwnedProduct(
                productId,
                seller.getId()
        );

        product.setStatus(ProductStatus.ARCHIVED);
    }

    /**
     * Gets the currently authenticated seller.
     */
    private Seller getAuthenticatedSeller() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required."
            );
        }

        UUID userId;

        try {
            userId = UUID.fromString(authentication.getName());

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user identity."
            );
        }

        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have a seller account."
                ));

        if (seller.getStatus() != SellerStatus.APPROVED) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your seller account is not approved."
            );
        }

        return seller;
    }

    /**
     * Ensures the seller has an active subscription.
     */
    private SellerSubscription getActiveSubscription(
            Seller seller) {

        return subscriptionRepository
                .findFirstBySeller_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                        seller.getId(),
                        SellerSubscriptionStatus.ACTIVE,
                        java.time.Instant.now()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "An active seller subscription is required."
                ));
    }

    /**
     * Ensures a product belongs to the authenticated seller.
     */
    private Product getOwnedProduct(
            UUID productId,
            UUID sellerId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        if (product.getOwnerType() != ProductOwnerType.SELLER
                || !sellerId.equals(product.getSellerId())) {

            // Do not reveal whether another seller owns the product.
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found."
            );
        }

        return product;
    }

    /**
     * Validates product prices.
     */
    private void validateProductPrices(
            BigDecimal price,
            BigDecimal compareAtPrice) {

        if (price == null
                || price.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product price must be greater than zero."
            );
        }

        if (compareAtPrice != null
                && compareAtPrice.compareTo(price) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Compare-at price cannot be lower than product price."
            );
        }
    }

    /**
     * Generates a unique product slug.
     */
    private String generateUniqueSlug(String name) {
        return generateUniqueSlug(name, null);
    }

    private String generateUniqueSlug(
            String name,
            UUID currentProductId) {

        String normalized = Normalizer.normalize(
                name,
                Normalizer.Form.NFD
        );

        String baseSlug = normalized
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");

        if (baseSlug.isBlank()) {
            baseSlug = "product";
        }

        String slug = baseSlug;
        int counter = 1;

        while (currentProductId == null
                ? productRepository.existsBySlug(slug)
                : productRepository.existsBySlugAndIdNot(
                        slug,
                        currentProductId)) {

            slug = baseSlug + "-" + counter++;
        }

        return slug;
    }
}