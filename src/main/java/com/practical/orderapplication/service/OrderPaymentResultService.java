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
public class OrderPaymentResultService {

    private final OrderRepository orderRepository;

    private final ApplicationEventPublisher eventPublisher;

    public OrderPaymentResultService(
            OrderRepository orderRepository,
            ApplicationEventPublisher eventPublisher) {

        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void processPaymentResult(PaymentResultEvent event) {

        Order order = orderRepository.findById(event.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order not found: " + event.orderId()
                ));

        if ("SUCCEEDED".equals(event.status())) {

            if (order.getStatus() == OrderStatus.CONFIRMED) {
                return;
            }

            if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                throw new IllegalStateException(
                        "Unexpected order status for successful payment: "
                                + order.getStatus()
                );
            }

            order.setStatus(OrderStatus.CONFIRMED);

            orderRepository.save(order);

            return;
        }

        if ("FAILED".equals(event.status())) {

            if (order.getStatus() == OrderStatus.CANCELLED) {
                return;
            }

            if (order.getStatus() != OrderStatus.PENDING_PAYMENT
                    && order.getStatus()
                    != OrderStatus.PENDING_INVENTORY_RELEASE) {

                throw new IllegalStateException(
                        "Unexpected order status for failed payment: "
                                + order.getStatus()
                );
            }

            // Mark compensation as pending.

            order.setStatus(
                    OrderStatus.PENDING_INVENTORY_RELEASE
            );

            orderRepository.save(order);

            // Trigger inventory compensation.
            // Even a duplicate failed result can safely request a
            // release again because Inventory release is idempotent.

            InventoryReleaseRequestedEvent releaseEvent =
                    new InventoryReleaseRequestedEvent(
                            UUID.randomUUID(),
                            1,
                            order.getOrder_id(),
                            event.paymentId(),
                            event.reason(),
                            Instant.now()
                    );

            eventPublisher.publishEvent(releaseEvent);

            return;
        }

        throw new IllegalArgumentException(
                "Unknown payment status: " + event.status()
        );
    }
}