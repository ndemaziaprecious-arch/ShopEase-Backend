package com.commerce.backend.review.service;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.commerce.backend.order.entity.OrderStatus;
import com.commerce.backend.order.repository.CustomerOrderRepository;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.product.entity.Product;
import com.commerce.backend.product.repository.ProductRepository;
import com.commerce.backend.review.dto.*;
import com.commerce.backend.review.entity.*;
import com.commerce.backend.review.repository.ProductReviewRepository;

@Service
public class ProductReviewService {
    private final ProductReviewRepository reviewRepository; private final CustomerOrderRepository orderRepository; private final ProductRepository productRepository;
    public ProductReviewService(ProductReviewRepository reviewRepository,CustomerOrderRepository orderRepository,ProductRepository productRepository){this.reviewRepository=reviewRepository;this.orderRepository=orderRepository;this.productRepository=productRepository;}
    @Transactional
    public ReviewResponseDto create(UUID customerId,UUID productId,UUID orderId,ReviewCreateRequestDto request){
        CustomerOrder order=orderRepository.findByIdAndCustomer_Id(orderId,customerId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Delivered order not found."));
        if(order.getStatus()!=OrderStatus.DELIVERED)throw new ResponseStatusException(HttpStatus.CONFLICT,"Reviews are available only after delivery.");
        boolean purchased=order.getItems().stream().anyMatch(i->i.getProduct()!=null&&i.getProduct().getId().equals(productId));
        if(!purchased)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You can review only products purchased in this order.");
        if(reviewRepository.existsByCustomer_IdAndProduct_Id(customerId,productId))throw new ResponseStatusException(HttpStatus.CONFLICT,"You have already reviewed this product.");
        Product product=productRepository.findById(productId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found."));
        ProductReview review=new ProductReview();review.setProduct(product);review.setCustomer(order.getCustomer());review.setOrder(order);review.setRating(request.rating().shortValue());review.setTitle(request.title());review.setComment(request.comment());review.setStatus(ReviewStatus.PENDING);
        return toDto(reviewRepository.save(review));
    }
    @Transactional(readOnly=true)
    public List<ReviewResponseDto> publicReviews(UUID productId){return reviewRepository.findByProduct_IdAndStatusOrderByCreatedAtDesc(productId,ReviewStatus.APPROVED).stream().map(this::toDto).toList();}
    @Transactional(readOnly=true)
    public List<ReviewResponseDto> pending(){return reviewRepository.findByStatusOrderByCreatedAtAsc(ReviewStatus.PENDING).stream().map(this::toDto).toList();}
    @Transactional
    public ReviewResponseDto moderate(UUID id,ReviewModerationRequestDto request){
        ProductReview r=reviewRepository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Review not found."));
        if(r.getStatus()!=ReviewStatus.PENDING)throw new ResponseStatusException(HttpStatus.CONFLICT,"Review has already been moderated.");
        if(request.status()==ReviewStatus.PENDING) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A review must be approved or rejected.");
        r.setStatus(request.status());r.setAdminNote(request.adminNote());return toDto(r);
    }
    private ReviewResponseDto toDto(ProductReview r){return new ReviewResponseDto(r.getId(),r.getProduct().getId(),r.getCustomer().getId(),r.getCustomer().getFirstName(),r.getCustomer().getLastName(),r.getOrder().getId(),r.getRating(),r.getTitle(),r.getComment(),r.getStatus(),r.getCreatedAt());}
}
