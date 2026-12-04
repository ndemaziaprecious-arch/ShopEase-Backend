package com.commerce.backend.admin.service;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.commerce.backend.admin.dto.AdminDashboardSummaryDto;
import com.commerce.backend.admin.dto.SellerDashboardSummaryDto;
import com.commerce.backend.order.entity.OrderStatus;
import com.commerce.backend.order.repository.CustomerOrderRepository;
import com.commerce.backend.order.repository.OrderPaymentRepository;
import com.commerce.backend.product.entity.ProductStatus;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.returns.entity.ReturnStatus;
import com.commerce.backend.returns.repository.ReturnRequestRepository;
import com.commerce.backend.review.entity.ReviewStatus;
import com.commerce.backend.review.repository.ProductReviewRepository;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.seller.service.SellerSubscriptionAccessService;
import com.commerce.backend.user.repository.UserRepository;

@Service
public class DashboardService {
    private final UserRepository userRepository; private final SellerRepository sellerRepository;
    private final ProductRepository productRepository; private final CustomerOrderRepository orderRepository;
    private final ReturnRequestRepository returnRepository; private final ProductReviewRepository reviewRepository;
    private final OrderPaymentRepository orderPaymentRepository; private final SellerSubscriptionAccessService sellerAccessService;
    public DashboardService(UserRepository userRepository,SellerRepository sellerRepository,ProductRepository productRepository,CustomerOrderRepository orderRepository,ReturnRequestRepository returnRepository,ProductReviewRepository reviewRepository,OrderPaymentRepository orderPaymentRepository,SellerSubscriptionAccessService sellerAccessService){
        this.userRepository=userRepository;this.sellerRepository=sellerRepository;this.productRepository=productRepository;this.orderRepository=orderRepository;this.returnRepository=returnRepository;this.reviewRepository=reviewRepository;this.orderPaymentRepository=orderPaymentRepository;this.sellerAccessService=sellerAccessService;
    }
    @Transactional(readOnly=true)
    public AdminDashboardSummaryDto adminSummary(){
        return new AdminDashboardSummaryDto(userRepository.count(),sellerRepository.count(),sellerRepository.countByStatus(SellerStatus.APPROVED),productRepository.count(),productRepository.countByStatus(ProductStatus.ACTIVE),productRepository.countByStatus(ProductStatus.PENDING_REVIEW),orderRepository.count(),orderRepository.countByStatus(OrderStatus.PENDING_PAYMENT),orderRepository.countByStatus(OrderStatus.CONFIRMED),orderRepository.countByStatus(OrderStatus.DELIVERED),returnRepository.countByStatus(ReturnStatus.OPEN),reviewRepository.countByStatus(ReviewStatus.PENDING),orderPaymentRepository.sumByStatus(com.commerce.backend.order.entity.OrderPaymentStatus.SUCCESSFUL));
    }
    @Transactional(readOnly=true)
    public SellerDashboardSummaryDto sellerSummary(UUID userId){
        var subscription=sellerAccessService.verifySellerAccess(userId); var seller=subscription.getSeller(); UUID sellerId=seller.getId();
        return new SellerDashboardSummaryDto(sellerId,seller.getBusinessName(),subscription.getExpiresAt(),productRepository.countBySellerId(sellerId),productRepository.countBySellerIdAndStatus(sellerId,ProductStatus.ACTIVE),productRepository.countBySellerIdAndStatus(sellerId,ProductStatus.PENDING_REVIEW),orderRepository.countOrdersForSellerByStatus(sellerId,OrderStatus.CONFIRMED),orderRepository.countOrdersForSellerByStatus(sellerId,OrderStatus.PROCESSING),orderRepository.countOrdersForSellerByStatus(sellerId,OrderStatus.SHIPPED),orderRepository.countOrdersForSellerByStatus(sellerId,OrderStatus.DELIVERED),orderRepository.sumDeliveredSalesForSeller(sellerId));
    }
}
