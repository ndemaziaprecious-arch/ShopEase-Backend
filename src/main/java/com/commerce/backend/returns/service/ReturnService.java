package com.commerce.backend.returns.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.commerce.backend.notification.service.NotificationService;
import com.commerce.backend.order.entity.*;
import com.commerce.backend.order.repository.CustomerOrderRepository;
import com.commerce.backend.order.service.OrderService;
import com.commerce.backend.returns.dto.*;
import com.commerce.backend.returns.entity.*;
import com.commerce.backend.returns.repository.*;

@Service
public class ReturnService {
    private final ReturnRequestRepository returnRepository; private final RefundRepository refundRepository;
    private final CustomerOrderRepository orderRepository; private final OrderService orderService;
    private final NotificationService notificationService;
    public ReturnService(ReturnRequestRepository returnRepository,RefundRepository refundRepository,CustomerOrderRepository orderRepository,OrderService orderService,NotificationService notificationService){this.returnRepository=returnRepository;this.refundRepository=refundRepository;this.orderRepository=orderRepository;this.orderService=orderService;this.notificationService=notificationService;}

    @Transactional
    public ReturnResponseDto create(UUID customerId,UUID orderId,ReturnRequestCreateDto request){
        CustomerOrder order=orderRepository.findByIdForUpdate(orderId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found."));
        if(!order.getCustomer().getId().equals(customerId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You cannot return another customer's order.");
        if(order.getStatus()!=OrderStatus.DELIVERED)throw new ResponseStatusException(HttpStatus.CONFLICT,"Only delivered orders can be returned.");
        if(returnRepository.existsByOrder_IdAndCustomer_IdAndStatusIn(orderId,customerId,List.of(ReturnStatus.OPEN,ReturnStatus.APPROVED,ReturnStatus.REFUND_PENDING,ReturnStatus.REFUNDED)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"A return request already exists for this order.");
        ReturnRequest r=new ReturnRequest();r.setOrder(order);r.setCustomer(order.getCustomer());r.setReason(request.reason().trim());r.setStatus(ReturnStatus.OPEN);r=returnRepository.save(r);
        orderService.changeStatus(order,OrderStatus.RETURN_REQUESTED,"Customer requested a return.",customerId);
        notificationService.notifyUser(customerId,"RETURN_OPENED","Return request received","Your return request for order "+order.getOrderNumber()+" has been received.","RETURN",r.getId());
        return toDto(r);
    }

    @Transactional(readOnly=true)
    public List<ReturnResponseDto> customerList(UUID customerId){return returnRepository.findByCustomer_IdOrderByRequestedAtDesc(customerId).stream().map(this::toDto).toList();}

    @Transactional(readOnly=true)
    public List<ReturnResponseDto> adminList(){return returnRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC,"requestedAt")).stream().map(this::toDto).toList();}

    @Transactional
    public ReturnResponseDto review(UUID returnId,ReturnReviewRequestDto request){
        ReturnRequest r=returnRepository.findById(returnId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Return request not found."));
        if(r.getStatus()!=ReturnStatus.OPEN)throw new ResponseStatusException(HttpStatus.CONFLICT,"This return request has already been reviewed.");
        r.setAdminNote(request.adminNote());r.setReviewedAt(Instant.now());
        if(Boolean.TRUE.equals(request.approved())){
            r.setStatus(ReturnStatus.REFUND_PENDING);
            Refund refund=new Refund();refund.setReturnRequest(r);refund.setAmountXaf(r.getOrder().getTotalXaf());refund.setMethod("MANUAL");refund.setStatus("PENDING_MANUAL");refundRepository.save(refund);
        }else r.setStatus(ReturnStatus.REJECTED);
        notificationService.notifyUser(r.getCustomer().getId(),"RETURN_REVIEWED","Return request reviewed","Your return request for order "+r.getOrder().getOrderNumber()+" was "+(request.approved()?"approved":"rejected")+".","RETURN",r.getId());
        return toDto(r);
    }

    @Transactional
    public ReturnResponseDto completeManualRefund(UUID returnId,RefundCompletionRequestDto request){
        ReturnRequest r=returnRepository.findById(returnId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Return request not found."));
        if(r.getStatus()!=ReturnStatus.REFUND_PENDING)throw new ResponseStatusException(HttpStatus.CONFLICT,"This return is not awaiting a refund.");
        Refund refund=refundRepository.findByReturnRequest_Id(returnId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Refund record not found."));
        if(!"PENDING_MANUAL".equals(refund.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Refund is already finalized.");
        refund.setStatus("COMPLETED");refund.setProviderReference(request.reference());refund.setCompletedAt(Instant.now());
        r.setStatus(ReturnStatus.REFUNDED);
        CustomerOrder order=r.getOrder();
        if(order.getStatus()==OrderStatus.RETURN_REQUESTED)orderService.changeStatus(order,OrderStatus.REFUNDED,"Manual refund recorded with reference "+request.reference()+".",null);
        notificationService.notifyUser(r.getCustomer().getId(),"REFUND_COMPLETED","Refund completed","A refund for order "+order.getOrderNumber()+" has been recorded.","RETURN",r.getId());
        return toDto(r);
    }

    private ReturnResponseDto toDto(ReturnRequest r){
        Refund f=refundRepository.findByReturnRequest_Id(r.getId()).orElse(null);
        return new ReturnResponseDto(r.getId(),r.getOrder().getId(),r.getOrder().getOrderNumber(),r.getReason(),r.getStatus(),r.getAdminNote(),f==null?null:f.getAmountXaf(),f==null?null:f.getStatus(),f==null?null:f.getProviderReference(),r.getRequestedAt(),r.getReviewedAt());
    }
}
