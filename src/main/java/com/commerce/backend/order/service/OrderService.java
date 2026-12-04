package com.commerce.backend.order.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.cart.entity.Cart;
import com.commerce.backend.cart.entity.CartItem;
import com.commerce.backend.cart.repository.CartRepository;
import com.commerce.backend.inventory.service.InventoryService;
import com.commerce.backend.notification.service.NotificationService;
import com.commerce.backend.order.dto.*;
import com.commerce.backend.order.entity.*;
import com.commerce.backend.order.repository.*;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.seller.service.SellerSubscriptionAccessService;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class OrderService {
    private final CartRepository cartRepository;
    private final CustomerOrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final SellerOrderFulfillmentRepository fulfillmentRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;
    private final SellerRepository sellerRepository;
    private final SellerSubscriptionAccessService sellerAccessService;
    private final com.commerce.backend.order.repository.OrderPaymentRepository orderPaymentRepository;
    private final BigDecimal shippingFeeXaf;

    public OrderService(CartRepository cartRepository, CustomerOrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository, SellerOrderFulfillmentRepository fulfillmentRepository,
            UserRepository userRepository, ProductRepository productRepository, InventoryService inventoryService,
            NotificationService notificationService, SellerRepository sellerRepository,
            SellerSubscriptionAccessService sellerAccessService,
            com.commerce.backend.order.repository.OrderPaymentRepository orderPaymentRepository,
            @Value("${app.checkout.shipping-fee-xaf:0}") long shippingFeeXaf) {
        this.cartRepository = cartRepository; this.orderRepository = orderRepository; this.historyRepository = historyRepository;
        this.fulfillmentRepository = fulfillmentRepository; this.userRepository = userRepository;
        this.productRepository = productRepository; this.inventoryService = inventoryService;
        this.notificationService = notificationService; this.sellerRepository = sellerRepository;
        this.sellerAccessService = sellerAccessService;
        this.orderPaymentRepository = orderPaymentRepository;
        if (shippingFeeXaf < 0) throw new IllegalArgumentException("Shipping fee cannot be negative.");
        this.shippingFeeXaf = BigDecimal.valueOf(shippingFeeXaf);
    }

    @Transactional
    public OrderResponseDto checkout(UUID customerId, CheckoutRequestDto request) {
        User customer = userRepository.findById(customerId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found."));
        Cart cart = cartRepository.findByUserIdForUpdate(customerId).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
        if (cart.getItems().isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");

        List<CartItem> cartItems = cart.getItems().stream().sorted(Comparator.comparing(i -> i.getProduct().getId())).toList();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findByIdForUpdate(cartItem.getProduct().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "A product in your cart no longer exists."));
            if (product.getStatus() != ProductStatus.ACTIVE) throw new ResponseStatusException(HttpStatus.CONFLICT, "Product is not available: " + product.getName());
            if (product.getSellerId() != null) {
                Seller owner = sellerRepository.findById(product.getSellerId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "The seller for this product is no longer available."));
                if (owner.getStatus() != SellerStatus.APPROVED)
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "The seller for this product is not approved.");
                sellerAccessService.getActiveSubscription(owner);
            }
            if (cartItem.getQuantity() < 1 || cartItem.getQuantity() > 99) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid cart quantity.");
            subtotal = subtotal.add(product.getPriceXaf().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }

        CustomerOrder order = new CustomerOrder();
        order.setOrderNumber("SHP-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT));
        order.setCustomer(customer);
        order.setPaymentMethod(request.paymentMethod());
        order.setStatus(request.paymentMethod() == OrderPaymentMethod.CASH_ON_DELIVERY ? OrderStatus.CONFIRMED : OrderStatus.PENDING_PAYMENT);
        order.setSubtotalXaf(subtotal);
        order.setShippingFeeXaf(shippingFeeXaf);
        order.setTotalXaf(subtotal.add(shippingFeeXaf));
        order.setRecipientName(request.recipientName().trim());
        order.setRecipientPhone(request.recipientPhone().trim());
        order.setAddressLine1(request.addressLine1().trim());
        order.setAddressLine2(blankToNull(request.addressLine2()));
        order.setCity(request.city().trim()); order.setRegion(request.region().trim());
        order.setCountry(request.country() == null || request.country().isBlank() ? "Cameroon" : request.country().trim());
        order.setDeliveryNote(blankToNull(request.deliveryNote()));

        Map<UUID, SellerOrderFulfillment> sellerFulfillments = new LinkedHashMap<>();
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findById(cartItem.getProduct().getId()).orElseThrow();
            BigDecimal lineTotal = product.getPriceXaf().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            CustomerOrderItem item = new CustomerOrderItem();
            item.setProduct(product); item.setSellerId(product.getSellerId());
            item.setProductName(product.getName()); item.setProductSku(product.getSku());
            item.setUnitPriceXaf(product.getPriceXaf()); item.setQuantity(cartItem.getQuantity()); item.setLineTotalXaf(lineTotal);
            order.addItem(item);
            if (product.getSellerId() != null) sellerFulfillments.computeIfAbsent(product.getSellerId(), ignored -> {
                SellerOrderFulfillment f = new SellerOrderFulfillment(); f.setOrder(order); f.setSellerId(product.getSellerId()); return f;
            });
        }

        CustomerOrder saved = orderRepository.saveAndFlush(order);
        Instant reserveUntil = Instant.now().plusSeconds(20 * 60L);
        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findById(cartItem.getProduct().getId()).orElseThrow();
            inventoryService.reserve(saved, product, cartItem.getQuantity(), reserveUntil);
        }
        if (request.paymentMethod() == OrderPaymentMethod.CASH_ON_DELIVERY) inventoryService.commitOrder(saved.getId());
        if (!sellerFulfillments.isEmpty()) {
            fulfillmentRepository.saveAll(sellerFulfillments.values());
            for (UUID sellerId : sellerFulfillments.keySet()) {
                sellerRepository.findById(sellerId).ifPresent(seller -> notificationService.notifyUser(
                    seller.getUser().getId(), "NEW_SELLER_ORDER", "New order received",
                    "A new order " + saved.getOrderNumber() + " contains products from your shop.", "ORDER", saved.getId()));
            }
        }
        historyRepository.save(new OrderStatusHistory(saved, null, saved.getStatus(), "Order created by customer.", customerId));
        cart.getItems().clear();
        notificationService.notifyUser(customerId, "ORDER_CREATED", "Order placed", "Your order " + saved.getOrderNumber() + " has been created.", "ORDER", saved.getId());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDto> customerOrders(UUID customerId) {
        return orderRepository.findByCustomer_IdOrderByCreatedAtDesc(customerId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getCustomerOrder(UUID customerId, UUID orderId) {
        CustomerOrder order = orderRepository.findByIdAndCustomer_Id(orderId, customerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        return toDto(order);
    }

    @Transactional(readOnly = true)
    public List<OrderHistoryResponseDto> history(UUID customerId, UUID orderId) {
        orderRepository.findByIdAndCustomer_Id(orderId, customerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        return historyRepository.findByOrder_IdOrderByCreatedAtAsc(orderId).stream()
            .map(h -> new OrderHistoryResponseDto(h.getPreviousStatus(), h.getNewStatus(), h.getNote(), h.getCreatedAt())).toList();
    }

    @Transactional
    public OrderResponseDto cancel(UUID customerId, UUID orderId) {
        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        if (!order.getCustomer().getId().equals(customerId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot cancel another customer's order.");
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            if (orderPaymentRepository.findByOrder_Id(orderId).isPresent())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "An MTN payment is already in progress. Check its status before cancelling.");
            inventoryService.releaseOrder(orderId, false);
        } else if (order.getStatus() == OrderStatus.CONFIRMED && order.getPaymentMethod() == OrderPaymentMethod.CASH_ON_DELIVERY) {
            inventoryService.releaseOrder(orderId, true);
        } else {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order can no longer be cancelled. Request a return after delivery where eligible.");
        }
        changeStatus(order, OrderStatus.CANCELLED, "Cancelled by customer.", customerId);
        notificationService.notifyUser(customerId, "ORDER_CANCELLED", "Order cancelled", "Your order " + order.getOrderNumber() + " was cancelled.", "ORDER", order.getId());
        return toDto(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDto> sellerOrders(UUID sellerUserId) {
        Seller seller = sellerRepository.findByUser_Id(sellerUserId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller account not found."));
        if (seller.getStatus() != SellerStatus.APPROVED) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your seller account is not approved.");
        return orderRepository.findOrdersForSeller(seller.getId()).stream().map(o -> toDtoForSeller(o, seller.getId())).toList();
    }

    @Transactional
    public OrderResponseDto updateSellerFulfillment(UUID sellerUserId, UUID orderId, String nextStatus) {
        Seller seller = sellerRepository.findByUser_Id(sellerUserId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller account not found."));
        if (seller.getStatus() != SellerStatus.APPROVED) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your seller account is not approved.");
        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        SellerOrderFulfillment fulfillment = fulfillmentRepository.findByOrder_IdAndSellerId(orderId, seller.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "This order has no items from your shop."));
        String current = fulfillment.getStatus();
        boolean valid = ("NEW".equals(current) && "PROCESSING".equals(nextStatus))
            || ("PROCESSING".equals(current) && "READY_FOR_PICKUP".equals(nextStatus));
        if (!valid) throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid seller fulfilment status transition.");
        fulfillment.setStatus(nextStatus);
        if (order.getStatus() == OrderStatus.CONFIRMED) changeStatus(order, OrderStatus.PROCESSING, "Seller started fulfilment.", sellerUserId);
        return toDtoForSeller(order, seller.getId());
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDto> adminOrders() {
        return orderRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")).stream().map(this::toDto).toList();
    }

    @Transactional
    public OrderResponseDto adminSetStatus(UUID orderId, OrderStatus nextStatus, String note, UUID adminId) {
        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        if (nextStatus == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            if (order.getStatus() == OrderStatus.PENDING_PAYMENT && orderPaymentRepository.findByOrder_Id(orderId).isPresent())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "An MTN payment is already in progress; reconcile it before cancelling.");
            if (order.getStatus() == OrderStatus.PENDING_PAYMENT || order.getPaymentMethod() == OrderPaymentMethod.CASH_ON_DELIVERY) inventoryService.releaseOrder(orderId, order.getStatus() == OrderStatus.CONFIRMED);
            else throw new ResponseStatusException(HttpStatus.CONFLICT, "A paid order must follow the return/refund process.");
        }
        boolean allowed = switch (order.getStatus()) {
            case CONFIRMED -> nextStatus == OrderStatus.PROCESSING || nextStatus == OrderStatus.SHIPPED || nextStatus == OrderStatus.CANCELLED;
            case PROCESSING -> nextStatus == OrderStatus.SHIPPED || nextStatus == OrderStatus.CANCELLED;
            case SHIPPED -> nextStatus == OrderStatus.DELIVERED;
            case PENDING_PAYMENT -> nextStatus == OrderStatus.CANCELLED;
            default -> false;
        };
        if (!allowed) throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid order status transition.");
        changeStatus(order, nextStatus, note, adminId);
        notificationService.notifyUser(order.getCustomer().getId(), "ORDER_STATUS", "Order update", "Your order " + order.getOrderNumber() + " is now " + nextStatus + ".", "ORDER", order.getId());
        return toDto(order);
    }

    @Transactional(readOnly = true)
    public CustomerOrder findOrderForPayment(UUID customerId, UUID orderId) {
        CustomerOrder order = orderRepository.findByIdAndCustomer_Id(orderId, customerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        return order;
    }

    @Transactional
    public void markPaid(CustomerOrder order, UUID paymentActorId) {
        CustomerOrder locked = orderRepository.findByIdForUpdate(order.getId()).orElseThrow();
        if (locked.getStatus() != OrderStatus.PENDING_PAYMENT) return;
        inventoryService.commitOrder(locked.getId());
        changeStatus(locked, OrderStatus.CONFIRMED, "MTN MoMo payment confirmed.", paymentActorId);
        notificationService.notifyUser(locked.getCustomer().getId(), "PAYMENT_SUCCESS", "Payment successful", "Payment for order " + locked.getOrderNumber() + " was confirmed.", "ORDER", locked.getId());
    }

    @Transactional
    public void markPaymentFailed(CustomerOrder order, String reason, UUID actorId) {
        CustomerOrder locked = orderRepository.findByIdForUpdate(order.getId()).orElseThrow();
        if (locked.getStatus() != OrderStatus.PENDING_PAYMENT) return;
        inventoryService.releaseOrder(locked.getId(), false);
        changeStatus(locked, OrderStatus.CANCELLED, "Payment failed or expired: " + reason, actorId);
        notificationService.notifyUser(locked.getCustomer().getId(), "PAYMENT_FAILED", "Payment failed", "Payment for order " + locked.getOrderNumber() + " failed. The order was cancelled.", "ORDER", locked.getId());
    }

    public void changeStatus(CustomerOrder order, OrderStatus next, String note, UUID actorId) {
        OrderStatus previous = order.getStatus(); order.setStatus(next);
        historyRepository.save(new OrderStatusHistory(order, previous, next, note, actorId));
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private OrderResponseDto toDtoForSeller(CustomerOrder order, UUID sellerId) {
        List<OrderItemResponseDto> items = order.getItems().stream().filter(i -> sellerId.equals(i.getSellerId()))
            .map(i -> new OrderItemResponseDto(i.getId(), i.getProduct() == null ? null : i.getProduct().getId(), i.getSellerId(), i.getProductName(), i.getProductSku(), i.getUnitPriceXaf(), i.getQuantity(), i.getLineTotalXaf())).toList();
        return new OrderResponseDto(order.getId(), order.getOrderNumber(), order.getStatus(), order.getPaymentMethod(), order.getSubtotalXaf(), order.getShippingFeeXaf(), order.getTotalXaf(), order.getRecipientName(), order.getRecipientPhone(), order.getAddressLine1(), order.getAddressLine2(), order.getCity(), order.getRegion(), order.getCountry(), order.getDeliveryNote(), items, order.getCreatedAt(), order.getUpdatedAt());
    }
    private OrderResponseDto toDto(CustomerOrder o) {
        List<OrderItemResponseDto> items = o.getItems().stream().map(i -> new OrderItemResponseDto(i.getId(), i.getProduct() == null ? null : i.getProduct().getId(), i.getSellerId(), i.getProductName(), i.getProductSku(), i.getUnitPriceXaf(), i.getQuantity(), i.getLineTotalXaf())).toList();
        return new OrderResponseDto(o.getId(), o.getOrderNumber(), o.getStatus(), o.getPaymentMethod(), o.getSubtotalXaf(), o.getShippingFeeXaf(), o.getTotalXaf(), o.getRecipientName(), o.getRecipientPhone(), o.getAddressLine1(), o.getAddressLine2(), o.getCity(), o.getRegion(), o.getCountry(), o.getDeliveryNote(), items, o.getCreatedAt(), o.getUpdatedAt());
    }
}
