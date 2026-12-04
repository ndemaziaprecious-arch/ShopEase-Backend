package com.commerce.backend.delivery.service;

import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.commerce.backend.delivery.dto.*;
import com.commerce.backend.delivery.entity.*;
import com.commerce.backend.delivery.repository.DeliveryRepository;
import com.commerce.backend.notification.service.NotificationService;
import com.commerce.backend.order.entity.CustomerOrder;
import com.commerce.backend.order.entity.OrderStatus;
import com.commerce.backend.order.repository.CustomerOrderRepository;
import com.commerce.backend.order.service.OrderService;

@Service
public class DeliveryService {
    private final DeliveryRepository deliveryRepository; private final CustomerOrderRepository orderRepository;
    private final OrderService orderService; private final NotificationService notificationService;
    public DeliveryService(DeliveryRepository deliveryRepository, CustomerOrderRepository orderRepository, OrderService orderService, NotificationService notificationService){this.deliveryRepository=deliveryRepository;this.orderRepository=orderRepository;this.orderService=orderService;this.notificationService=notificationService;}

    @Transactional
    public DeliveryResponseDto create(UUID orderId, String carrier, String note) {
        CustomerOrder order=orderRepository.findByIdForUpdate(orderId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found."));
        if(order.getStatus()!=OrderStatus.CONFIRMED && order.getStatus()!=OrderStatus.PROCESSING) throw new ResponseStatusException(HttpStatus.CONFLICT,"Only confirmed or processing orders can be prepared for delivery.");
        if(deliveryRepository.findByOrder_Id(orderId).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"A delivery record already exists for this order.");
        Delivery d=new Delivery(); d.setOrder(order); d.setCarrier(carrier); d.setDeliveryNote(note); d.setStatus(DeliveryStatus.PREPARING);
        return toDto(deliveryRepository.save(d));
    }

    @Transactional
    public DeliveryResponseDto update(UUID orderId, DeliveryUpdateRequestDto request, UUID adminId) {
        Delivery d=deliveryRepository.findByOrder_Id(orderId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Delivery not found."));
        DeliveryStatus current=d.getStatus(), next=request.status();
        boolean allowed=switch(current){case PREPARING->next==DeliveryStatus.IN_TRANSIT||next==DeliveryStatus.FAILED;case IN_TRANSIT->next==DeliveryStatus.OUT_FOR_DELIVERY||next==DeliveryStatus.DELIVERED||next==DeliveryStatus.FAILED;case OUT_FOR_DELIVERY->next==DeliveryStatus.DELIVERED||next==DeliveryStatus.FAILED;case FAILED->next==DeliveryStatus.IN_TRANSIT;case DELIVERED->false;};
        if(!allowed) throw new ResponseStatusException(HttpStatus.CONFLICT,"Invalid delivery status transition.");
        if(request.carrier()!=null) d.setCarrier(request.carrier());
        if(request.trackingCode()!=null) {
            deliveryRepository.findByTrackingCode(request.trackingCode()).ifPresent(existing -> {
                if (!existing.getId().equals(d.getId())) throw new ResponseStatusException(HttpStatus.CONFLICT, "This tracking code is already assigned.");
            });
            d.setTrackingCode(request.trackingCode());
        }
        if(request.deliveryNote()!=null) d.setDeliveryNote(request.deliveryNote());
        d.setStatus(next);
        if(next==DeliveryStatus.IN_TRANSIT && d.getDispatchedAt()==null) d.setDispatchedAt(Instant.now());
        if(next==DeliveryStatus.DELIVERED) {
            d.setDeliveredAt(Instant.now());
            orderService.adminSetStatus(orderId,OrderStatus.DELIVERED,"Delivery marked completed.",adminId);
            notificationService.notifyUser(d.getOrder().getCustomer().getId(),"ORDER_DELIVERED","Order delivered","Your order "+d.getOrder().getOrderNumber()+" has been delivered.","ORDER",orderId);
        } else if(next==DeliveryStatus.IN_TRANSIT && d.getOrder().getStatus()!=OrderStatus.SHIPPED) {
            orderService.adminSetStatus(orderId,OrderStatus.SHIPPED,"Order dispatched.",adminId);
            notificationService.notifyUser(d.getOrder().getCustomer().getId(),"ORDER_SHIPPED","Order shipped","Your order "+d.getOrder().getOrderNumber()+" is on its way.","ORDER",orderId);
        }
        return toDto(d);
    }

    @Transactional(readOnly=true)
    public DeliveryResponseDto customerTracking(UUID customerId,UUID orderId){
        CustomerOrder order=orderRepository.findByIdAndCustomer_Id(orderId,customerId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found."));
        Delivery d=deliveryRepository.findByOrder_Id(orderId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Delivery has not yet been arranged."));
        return toDto(d);
    }

    @Transactional(readOnly=true)
    public DeliveryResponseDto adminTracking(UUID orderId){return toDto(deliveryRepository.findByOrder_Id(orderId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Delivery not found.")));}
    private DeliveryResponseDto toDto(Delivery d){return new DeliveryResponseDto(d.getId(),d.getOrder().getId(),d.getOrder().getOrderNumber(),d.getCarrier(),d.getTrackingCode(),d.getStatus(),d.getDispatchedAt(),d.getDeliveredAt(),d.getDeliveryNote(),d.getUpdatedAt());}
}
