package com.practical.orderapplication.service;

import com.practical.orderapplication.outbox.OutboxEvent;
import tools.jackson.databind.json.JsonMapper;
import com.practical.orderapplication.client.ProductCatalogClient;

import com.practical.orderapplication.dto.CreateOrderRequest;
import com.practical.orderapplication.dto.CreateOrderItemRequest;
import com.practical.orderapplication.dto.ProductDetails;
import com.practical.orderapplication.dto.OrderResponse;
import com.practical.orderapplication.dto.OrderItemResponse;

import com.practical.orderapplication.dto.event.OrderCreatedEvent;
import com.practical.orderapplication.dto.event.OrderItemEvent;

import com.practical.orderapplication.entity.Order;
import com.practical.orderapplication.entity.OrderLine;
import com.practical.orderapplication.entity.OrderStatus;

import com.practical.orderapplication.outbox.OutboxEventRepository;
import com.practical.orderapplication.repository.OrderRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    private final ProductCatalogClient productCatalogClient;

    private final ApplicationEventPublisher eventPublisher;

    private final JsonMapper jsonMapper;

    private final OutboxEventRepository outboxRepository;

    public OrderServiceImpl(
            OrderRepository orderRepository,
            ProductCatalogClient productCatalogClient,
            ApplicationEventPublisher eventPublisher, JsonMapper jsonMapper, OutboxEventRepository outboxRepository) {

        this.orderRepository = orderRepository;
        this.productCatalogClient = productCatalogClient;
        this.eventPublisher = eventPublisher;
        this.jsonMapper = jsonMapper;
        this.outboxRepository = outboxRepository;
    }

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {

        // STEP 1: Validate request
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException(
                    "Order must contain at least one item"
            );
        }

        // STEP 2: Initialize Order
        Order order = new Order();

        order.setCustomerId(request.customerId());

        order.setStatus(OrderStatus.PENDING_INVENTORY);

        BigDecimal totalPrice = BigDecimal.ZERO;

        List<OrderItemEvent> eventItems = new ArrayList<>();

        Set<Long> processedProductIds = new HashSet<>();

        // STEP 3: Process each requested product

        for (CreateOrderItemRequest itemRequest : request.items()) {

            Long productId = itemRequest.productId();

            Integer quantity = itemRequest.quantity();

            // Prevent duplicate product lines in this implementation

            if (!processedProductIds.add(productId)) {
                throw new IllegalArgumentException(
                        "Duplicate product ID: " + productId
                );
            }

            // STEP 4: Retrieve actual product details from Retail

            ProductDetails product =
                    productCatalogClient.getProduct(productId);

            if (!product.active()) {
                throw new IllegalArgumentException(
                        "Product is not available: " + productId
                );
            }

            if (product.unitPrice() == null
                    || product.unitPrice().signum() < 0) {
                throw new IllegalStateException(
                        "Invalid price for product: " + productId
                );
            }

            // STEP 5: Create OrderLine entity

            OrderLine orderLine = new OrderLine();

            orderLine.setProductId(product.productId());

            orderLine.setProductName(product.productName());

            orderLine.setUnitPrice(product.unitPrice());

            orderLine.setQuantity(quantity);

            // Maintain bidirectional relationship

            order.addItem(orderLine);

            // STEP 6: Calculate item subtotal

            BigDecimal subtotal = product.unitPrice()
                    .multiply(BigDecimal.valueOf(quantity));

            totalPrice = totalPrice.add(subtotal);

            // STEP 7: Prepare Kafka event item

            eventItems.add(
                    new OrderItemEvent(
                            product.productId(),
                            quantity
                    )
            );
        }

        // STEP 8: Set total order price

        order.setTotal_price(totalPrice);

        // STEP 9: Save Order and OrderLines

        Order savedOrder = orderRepository.save(order);

        // STEP 10: Prepare OrderCreatedEvent

        OrderCreatedEvent orderEvent = new OrderCreatedEvent(

                UUID.randomUUID(),

                1,

                savedOrder.getOrder_id(),

                savedOrder.getCustomerId(),

                Instant.now(),

                eventItems
        );

        String eventPayload =
                jsonMapper.writeValueAsString(orderEvent);

        OutboxEvent outboxEvent = OutboxEvent.create(

                "Order",

                savedOrder.getOrder_id().toString(),

                "OrderCreatedEvent",

                eventPayload
        );

        // STEP 11: Publish Spring application event.
        // Kafka publishing happens AFTER database commit.

        outboxRepository.save(outboxEvent);

        // STEP 12: Prepare API response

        List<OrderItemResponse> responseItems =
                savedOrder.getItems().stream()
                        .map(item -> {

                            BigDecimal subtotal =
                                    item.getUnitPrice().multiply(
                                            BigDecimal.valueOf(
                                                    item.getQuantity()
                                            )
                                    );

                            return new OrderItemResponse(
                                    item.getProductId(),
                                    item.getProductName(),
                                    item.getUnitPrice(),
                                    item.getQuantity(),
                                    subtotal
                            );
                        })
                        .toList();

        return new OrderResponse(

                savedOrder.getOrder_id(),

                savedOrder.getCustomerId(),

                savedOrder.getTotal_price(),

                savedOrder.getStatus().name(),

                responseItems

        );
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found: " + orderId
                ));

        List<OrderItemResponse> responseItems =
                order.getItems().stream()
                        .map(item -> new OrderItemResponse(
                                item.getProductId(),
                                item.getProductName(),
                                item.getUnitPrice(),
                                item.getQuantity(),
                                item.getUnitPrice().multiply(
                                        java.math.BigDecimal.valueOf(
                                                item.getQuantity()
                                        )
                                )
                        ))
                        .toList();

        return new OrderResponse(
                order.getOrder_id(),
                order.getCustomerId(),
                order.getTotal_price(),
                order.getStatus().name(),
                responseItems
        );
    }
}