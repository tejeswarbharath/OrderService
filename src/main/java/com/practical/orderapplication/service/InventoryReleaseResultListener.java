package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.InventoryReleaseResultEvent;
import com.practical.orderapplication.entity.Order;
import com.practical.orderapplication.entity.OrderStatus;
import com.practical.orderapplication.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryReleaseResultListener {

    private static final Logger log =
            LoggerFactory.getLogger(
                    InventoryReleaseResultListener.class
            );

    private final OrderRepository orderRepository;

    public InventoryReleaseResultListener(
            OrderRepository orderRepository) {

        this.orderRepository = orderRepository;
    }

    @KafkaListener(
            topics = "inventory-release-results-topic",
            groupId = "order-inventory-release-result-group",
            containerFactory =
                    "inventoryReleaseResultKafkaListenerContainerFactory"
    )
    @Transactional
    public void consumeInventoryReleaseResult(
            InventoryReleaseResultEvent event) {

        log.info(
                "Inventory release result received. Order: {}, Status: {}",
                event.orderId(),
                event.status()
        );

        Order order = orderRepository.findById(event.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order not found: " + event.orderId()
                ));

        if ("RELEASED".equals(event.status())) {

            if (order.getStatus() == OrderStatus.CANCELLED) {
                return;
            }

            if (order.getStatus()
                    != OrderStatus.PENDING_INVENTORY_RELEASE) {

                throw new IllegalStateException(
                        "Unexpected order status for inventory release: "
                                + order.getStatus()
                );
            }

            order.setStatus(OrderStatus.CANCELLED);

            orderRepository.save(order);

            log.info(
                    "Order {} cancelled. Inventory stock released.",
                    event.orderId()
            );

        } else {

            log.error(
                    "Inventory release failed for Order {}: {}",
                    event.orderId(),
                    event.reason()
            );

            // Keep PENDING_INVENTORY_RELEASE for investigation.
            // Do not falsely mark the order as cancelled.
        }
    }
}