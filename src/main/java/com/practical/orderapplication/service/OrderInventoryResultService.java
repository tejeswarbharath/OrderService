package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.*;
import com.practical.orderapplication.entity.Order;
import com.practical.orderapplication.entity.OrderStatus;
import com.practical.orderapplication.repository.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class OrderInventoryResultService {

    private final OrderRepository orderRepository;

    private final ApplicationEventPublisher eventPublisher;

    public OrderInventoryResultService(
            OrderRepository orderRepository,
            ApplicationEventPublisher eventPublisher) {

        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void processInventoryResult(
            InventoryReservationResultEvent event) {

        Order order = orderRepository.findById(event.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order not found: " + event.orderId()
                ));

        if (order.getStatus() != OrderStatus.PENDING_INVENTORY) {

            // Duplicate or stale result. Do not initiate payment again.

            return;
        }

        if ("RESERVED".equals(event.status())) {

            order.setStatus(OrderStatus.PENDING_PAYMENT);

            orderRepository.save(order);

            // Publish local Spring event.
            // Kafka publisher runs AFTER transaction commit.

            PaymentRequestedEvent paymentEvent =
                    new PaymentRequestedEvent(
                            UUID.randomUUID(),
                            1,
                            order.getOrder_id(),
                            order.getCustomerId(),
                            order.getTotal_price(),
                            Instant.now()
                    );

            eventPublisher.publishEvent(paymentEvent);

        } else if ("REJECTED".equals(event.status())) {

            order.setStatus(OrderStatus.CANCELLED);

            orderRepository.save(order);

        } else {

            throw new IllegalArgumentException(
                    "Unknown inventory status: " + event.status()
            );
        }
    }
}