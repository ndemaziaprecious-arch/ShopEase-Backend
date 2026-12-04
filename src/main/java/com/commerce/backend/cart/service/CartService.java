package com.commerce.backend.cart.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.cart.dto.AddCartItemRequestDto;
import com.commerce.backend.cart.dto.CartItemResponseDto;
import com.commerce.backend.cart.dto.CartResponseDto;
import com.commerce.backend.cart.dto.UpdateCartItemRequestDto;
import com.commerce.backend.cart.entity.Cart;
import com.commerce.backend.cart.entity.CartItem;
import com.commerce.backend.cart.repository.CartItemRepository;
import com.commerce.backend.cart.repository.CartRepository;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductImage;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.repository.UserRepository;

@Service
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CartResponseDto getMyCart(UUID userId) {
        Cart cart = cartRepository.findByUser_Id(userId)
                .orElse(null);
        if (cart == null) {
            return new CartResponseDto(null, List.of(), 0, BigDecimal.ZERO, null);
        }
        return toResponse(cart);
    }

    public CartResponseDto addItem(UUID userId, AddCartItemRequestDto request) {
        validateQuantity(request.quantity());
        Cart cart = getOrCreateLockedCart(userId);
        Product product = findPurchasableProduct(request.productId());

        CartItem item = cartItemRepository
                .findByCart_IdAndProduct_Id(cart.getId(), product.getId())
                .orElse(null);

        int newQuantity = request.quantity();
        if (item != null) {
            newQuantity += item.getQuantity();
        }
        validateQuantity(newQuantity);

        if (item == null) {
            item = new CartItem();
            item.setProduct(product);
            item.setQuantity(newQuantity);
            cart.addItem(item);
        } else {
            item.setQuantity(newQuantity);
        }

        cart.touch();
        cartRepository.save(cart);
        return toResponse(cart);
    }

    public CartResponseDto updateItem(
            UUID userId, UUID itemId, UpdateCartItemRequestDto request) {
        validateQuantity(request.quantity());
        Cart cart = getExistingCart(userId);
        CartItem item = cartItemRepository
                .findByIdAndCart_Id(itemId, cart.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Cart item not found."));
        findPurchasableProduct(item.getProduct().getId());
        item.setQuantity(request.quantity());
        cart.touch();
        return toResponse(cart);
    }

    public CartResponseDto removeItem(UUID userId, UUID itemId) {
        Cart cart = getExistingCart(userId);
        CartItem item = cartItemRepository
                .findByIdAndCart_Id(itemId, cart.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Cart item not found."));
        cart.removeItem(item);
        cart.touch();
        return toResponse(cart);
    }

    public void clearCart(UUID userId) {
        Cart cart = getExistingCart(userId);
        cart.getItems().clear();
        cart.touch();
    }

    private Cart getOrCreateLockedCart(UUID userId) {
        Cart existing = cartRepository.findByUserIdForUpdate(userId).orElse(null);
        if (existing != null) {
            return existing;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User account not found."));

        Cart cart = new Cart();
        cart.setUser(user);

        try {
            cartRepository.saveAndFlush(cart);
        } catch (DataIntegrityViolationException ex) {
            // Another concurrent request created the cart first; lock and load it.
        }

        return getExistingCart(userId);
    }

    private Cart getExistingCart(UUID userId) {
        return cartRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Cart not found."));
    }

    private Product findPurchasableProduct(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found."));
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This product is not currently available.");
        }
        return product;
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity < 1 || quantity > 99) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Quantity must be between 1 and 99.");
        }
    }

    private CartResponseDto toResponse(Cart cart) {
        List<CartItemResponseDto> itemResponses = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalItems = 0;

        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            BigDecimal unitPrice = product.getPriceXaf();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
            String imageUrl = product.getImages().stream()
                    .filter(ProductImage::isPrimary)
                    .map(ProductImage::getImageUrl)
                    .findFirst()
                    .orElse(null);

            itemResponses.add(new CartItemResponseDto(
                    item.getId(), product.getId(), product.getName(),
                    product.getSlug(), imageUrl, unitPrice,
                    item.getQuantity(), lineTotal));
            subtotal = subtotal.add(lineTotal);
            totalItems += item.getQuantity();
        }

        return new CartResponseDto(
                cart.getId(), List.copyOf(itemResponses), totalItems,
                subtotal, cart.getUpdatedAt());
    }
}