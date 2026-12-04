
package com.commerce.backend.product.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import com.commerce.backend.product.entity.CloudinaryCleanupJob;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductImage;
import com.commerce.backend.product.entity.ProductOwnerType;
import com.commerce.backend.product.entity.ProductStatus;

import com.commerce.backend.product.repository.CloudinaryCleanupJobRepository;
import com.commerce.backend.product.repository.ProductImageRepository;
import com.commerce.backend.product.repository.ProductRepository;

import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.service.SellerSubscriptionAccessService;

@Service
public class ProductImageService {

    private static final Logger log =
            LoggerFactory.getLogger(ProductImageService.class);

    private static final int MAX_IMAGES_PER_PRODUCT = 5;

    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;

    private final Cloudinary cloudinary;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final CloudinaryCleanupJobRepository cloudinaryCleanupJobRepository;
    private final CloudinaryCleanupJobWriter cleanupJobWriter;
    private final SellerSubscriptionAccessService subscriptionAccessService;

    public ProductImageService(
            Cloudinary cloudinary,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            CloudinaryCleanupJobRepository cloudinaryCleanupJobRepository,
            CloudinaryCleanupJobWriter cleanupJobWriter,
            SellerSubscriptionAccessService subscriptionAccessService) {

        this.cloudinary = cloudinary;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.cloudinaryCleanupJobRepository = cloudinaryCleanupJobRepository;
        this.cleanupJobWriter = cleanupJobWriter;
        this.subscriptionAccessService = subscriptionAccessService;
    }

    // =========================================================
    // SELLER IMAGE UPLOAD
    // =========================================================

    @Transactional
    public ProductImage uploadSellerProductImage(
            UUID productId,
            MultipartFile file) {

        Seller seller = getAuthenticatedSeller();

        verifyActiveSubscription(seller);

        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifySellerOwnership(product, seller);

        return uploadImage(product, file);
    }

    // =========================================================
    // SHOEASE ADMIN IMAGE UPLOAD
    // =========================================================

    @Transactional
    public ProductImage uploadShopEaseProductImage(
            UUID productId,
            MultipartFile file) {

        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifyShopEaseOwnership(product);

        return uploadImage(product, file);
    }

    // =========================================================
    // IMAGE UPLOAD IMPLEMENTATION
    // =========================================================

    private ProductImage uploadImage(
            Product product,
            MultipartFile file) {

        validateImage(file);

        long currentImageCount =
                productImageRepository.countByProduct_Id(product.getId());

        if (currentImageCount >= MAX_IMAGES_PER_PRODUCT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A product cannot have more than 5 images."
            );
        }

        String detectedFormat = detectImageFormat(file);

        boolean isFirstImage = currentImageCount == 0;

        String publicId = UUID.randomUUID().toString();

        Map<?, ?> uploadResult;

        try {

            byte[] imageBytes = file.getBytes();

            uploadResult = cloudinary.uploader().upload(
                    imageBytes,
                    ObjectUtils.asMap(
                            "folder", "shopease/products/" + product.getId(),
                            "public_id", publicId,
                            "resource_type", "image",
                            "format", detectedFormat,
                            "overwrite", false
                    )
            );

        } catch (IOException exception) {

            log.error(
                    "IOException while reading uploaded image for product {}. Filename: {}. File size: {} bytes.",
                    product.getId(),
                    file.getOriginalFilename(),
                    file.getSize(),
                    exception
            );

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read the uploaded image.",
                    exception
            );

        } catch (Exception exception) {

            log.error(
                    "Cloudinary upload failed for product {}. Filename: {}.",
                    product.getId(),
                    file.getOriginalFilename(),
                    exception
            );

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Image upload failed. Please try again.",
                    exception
            );
        }

        String secureUrl = uploadResult == null
                ? null
                : (String) uploadResult.get("secure_url");

        String cloudinaryPublicId = uploadResult == null
                ? null
                : (String) uploadResult.get("public_id");

        if (secureUrl == null || secureUrl.isBlank()
                || cloudinaryPublicId == null
                || cloudinaryPublicId.isBlank()) {

            String cleanupPublicId =
                    cloudinaryPublicId != null && !cloudinaryPublicId.isBlank()
                            ? cloudinaryPublicId
                            : "shopease/products/" + product.getId() + "/" + publicId;

            scheduleCloudinaryDeletionOnRollback(cleanupPublicId);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Cloudinary returned an invalid upload response."
            );
        }

        // If a database operation fails, enqueue Cloudinary cleanup
        // after the transaction rolls back.
        scheduleCloudinaryDeletionOnRollback(cloudinaryPublicId);

        ProductImage image = new ProductImage();

        image.setProduct(product);
        image.setImageUrl(secureUrl);
        image.setPublicId(cloudinaryPublicId);
        image.setDisplayOrder((int) currentImageCount);
        image.setPrimary(isFirstImage);

        product.addImage(image);

        return productImageRepository.save(image);
    }

    // =========================================================
    // SELLER IMAGE RETRIEVAL
    // =========================================================

    @Transactional(readOnly = true)
    public List<ProductImage> getSellerProductImages(UUID productId) {

        Seller seller = getAuthenticatedSeller();

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifySellerOwnership(product, seller);

        return productImageRepository
                .findByProduct_IdOrderByDisplayOrderAsc(productId);
    }

    // =========================================================
    // SHOEASE IMAGE RETRIEVAL
    // =========================================================

    @Transactional(readOnly = true)
    public List<ProductImage> getShopEaseProductImages(UUID productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifyShopEaseOwnership(product);

        return productImageRepository
                .findByProduct_IdOrderByDisplayOrderAsc(productId);
    }

    // =========================================================
    // PUBLIC IMAGE RETRIEVAL
    // =========================================================

    @Transactional(readOnly = true)
    public List<ProductImage> getPublicProductImages(UUID productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found."
            );
        }

        return productImageRepository
                .findByProduct_IdOrderByDisplayOrderAsc(productId);
    }

    // =========================================================
    // CHANGE PRIMARY IMAGE
    // =========================================================

    @Transactional
    public ProductImage setSellerPrimaryImage(
            UUID productId,
            UUID imageId) {

        Seller seller = getAuthenticatedSeller();

        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifySellerOwnership(product, seller);

        return changePrimaryImage(productId, imageId);
    }

    @Transactional
    public ProductImage setShopEasePrimaryImage(
            UUID productId,
            UUID imageId) {

        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifyShopEaseOwnership(product);

        return changePrimaryImage(productId, imageId);
    }

    private ProductImage changePrimaryImage(
            UUID productId,
            UUID imageId) {

        ProductImage newPrimary = productImageRepository
                .findByIdAndProduct_Id(imageId, productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product image not found."
                ));

        ProductImage currentPrimary = productImageRepository
                .findByProduct_IdAndPrimaryTrue(productId)
                .orElse(null);

        if (currentPrimary != null
                && currentPrimary.getId().equals(newPrimary.getId())) {

            return currentPrimary;
        }

        if (currentPrimary != null) {

            currentPrimary.setPrimary(false);

            productImageRepository.saveAndFlush(currentPrimary);
        }

        newPrimary.setPrimary(true);

        return productImageRepository.save(newPrimary);
    }

    // =========================================================
    // DELETE SELLER IMAGE
    // =========================================================

    @Transactional
    public void deleteSellerProductImage(
            UUID productId,
            UUID imageId) {

        Seller seller = getAuthenticatedSeller();

        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifySellerOwnership(product, seller);

        deleteProductImage(productId, imageId);
    }

    // =========================================================
    // DELETE SHOEASE IMAGE
    // =========================================================

    @Transactional
    public void deleteShopEaseProductImage(
            UUID productId,
            UUID imageId) {

        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found."
                ));

        verifyShopEaseOwnership(product);

        deleteProductImage(productId, imageId);
    }

    // =========================================================
    // SHARED IMAGE DELETION
    // =========================================================

    private void deleteProductImage(
            UUID productId,
            UUID imageId) {

        ProductImage image = productImageRepository
                .findByIdAndProduct_Id(imageId, productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product image not found."
                ));

        CloudinaryCleanupJob cleanupJob = new CloudinaryCleanupJob();
        cleanupJob.setPublicId(image.getPublicId());
        cleanupJob.setStatus("PENDING");

        productImageRepository.delete(image);
        productImageRepository.flush();

        List<ProductImage> remainingImages =
                productImageRepository
                        .findByProduct_IdOrderByDisplayOrderAsc(productId);

        boolean hasPrimaryImage = remainingImages.stream()
                .anyMatch(ProductImage::isPrimary);

        // A product with images must have exactly one primary image.
        if (!remainingImages.isEmpty() && !hasPrimaryImage) {
            remainingImages.get(0).setPrimary(true);
        }

        // Keep display positions contiguous after deletion.
        for (int i = 0; i < remainingImages.size(); i++) {
            remainingImages.get(i).setDisplayOrder(i);
        }

        if (!remainingImages.isEmpty()) {
            productImageRepository.saveAll(remainingImages);
            productImageRepository.flush();
        }

        // Cleanup job is committed atomically with the database deletion.
        cloudinaryCleanupJobRepository.save(cleanupJob);
    }

    // =========================================================
    // IMAGE VALIDATION
    // =========================================================

    private void validateImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select an image."
            );
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Image size cannot exceed 5 MB."
            );
        }

        detectImageFormat(file);
    }

    private String detectImageFormat(MultipartFile file) {

        try {

            byte[] bytes = file.getBytes();

            // JPEG signature
            if (bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF) {

                return "jpg";
            }

            // PNG signature
            if (bytes.length >= 8
                    && (bytes[0] & 0xFF) == 0x89
                    && bytes[1] == 0x50
                    && bytes[2] == 0x4E
                    && bytes[3] == 0x47
                    && bytes[4] == 0x0D
                    && bytes[5] == 0x0A
                    && bytes[6] == 0x1A
                    && bytes[7] == 0x0A) {

                return "png";
            }

            // WebP signature
            if (bytes.length >= 12
                    && bytes[0] == 'R'
                    && bytes[1] == 'I'
                    && bytes[2] == 'F'
                    && bytes[3] == 'F'
                    && bytes[8] == 'W'
                    && bytes[9] == 'E'
                    && bytes[10] == 'B'
                    && bytes[11] == 'P') {

                return "webp";
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only JPEG, PNG and WebP images are supported."
            );

        } catch (IOException exception) {

            log.error(
                    "Unable to read image during format validation. Filename: {}",
                    file.getOriginalFilename(),
                    exception
            );

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to validate the uploaded image.",
                    exception
            );
        }
    }

    // =========================================================
    // SELLER AUTHENTICATION
    // =========================================================

    private Seller getAuthenticatedSeller() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null) {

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
                    "Invalid authentication identity."
            );
        }

        return subscriptionAccessService.getApprovedSeller(userId);
    }

    // =========================================================
    // ACTIVE SUBSCRIPTION VALIDATION
    // =========================================================

    private void verifyActiveSubscription(Seller seller) {

        subscriptionAccessService.getActiveSubscription(seller);
    }

    // =========================================================
    // OWNERSHIP VALIDATION
    // =========================================================

    private void verifySellerOwnership(
            Product product,
            Seller seller) {

        if (product.getOwnerType() != ProductOwnerType.SELLER
                || !seller.getId().equals(product.getSellerId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found."
            );
        }
    }

    private void verifyShopEaseOwnership(Product product) {

        if (product.getOwnerType() != ProductOwnerType.SHOP_EASE
                || product.getSellerId() != null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "ShopEase product not found."
            );
        }
    }

    // =========================================================
    // CLOUDINARY ROLLBACK CLEANUP
    // =========================================================

    private void scheduleCloudinaryDeletionOnRollback(String publicId) {

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {

            throw new IllegalStateException(
                    "Transaction synchronization is unavailable."
            );
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status != STATUS_ROLLED_BACK) {
                            return;
                        }

                        try {

                            cleanupJobWriter.enqueue(publicId);

                            log.info(
                                    "Cloudinary cleanup job queued successfully for public ID: {}",
                                    publicId
                            );

                        } catch (Exception exception) {

                            log.error(
                                    "CRITICAL: Failed to queue Cloudinary cleanup for public ID: {}. Manual reconciliation may be required.",
                                    publicId,
                                    exception
                            );
                        }
                    }
                }
        );
    }
}
