package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.InventoryReservationResultEvent;
import com.practical.orderapplication.entity.Order;
import com.practical.orderapplication.entity.OrderStatus;
import com.practical.orderapplication.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderInventoryResultService {

    private final OrderRepository orderRepository;

    public OrderInventoryResultService(
            OrderRepository orderRepository) {

        this.orderRepository = orderRepository;
    }

    @Transactional
    public void processInventoryResult(
            InventoryReservationResultEvent event) {

        // STEP 1: Retrieve Order

        Order order = orderRepository.findById(event.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order not found: " + event.orderId()
                ));

        // STEP 2: Determine the new order status

        OrderStatus newStatus = switch (event.status()) {

            case "RESERVED" ->
                    OrderStatus.PENDING_PAYMENT;

            case "REJECTED" ->
                    OrderStatus.CANCELLED;

            default -> throw new IllegalArgumentException(
                    "Unknown inventory reservation status: "
                            + event.status()
            );
        };

        // STEP 3: Handle duplicate Kafka delivery

        if (order.getStatus() == newStatus) {

            System.out.println(
                    "Duplicate inventory result ignored for Order: "
                            + order.getOrder_id()
            );

            return;
        }

        // STEP 4: Only pending orders can be updated.

        if (order.getStatus() != OrderStatus.PENDING_INVENTORY) {

            System.out.println(
                    "Ignoring unexpected inventory result for Order: "
                            + order.getOrder_id()
            );

            return;
        }

        // STEP 5: Update order status

        order.setStatus(newStatus);

        orderRepository.save(order);

        System.out.println(
                "Order status updated. Order ID: "
                        + order.getOrder_id()
                        + ", New Status: " + newStatus
        );
    }
}