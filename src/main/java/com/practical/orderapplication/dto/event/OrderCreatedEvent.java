package com.practical.orderapplication.dto.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        int eventVersion,
        Long orderId,
        String customerId,
        Instant occurredAt,
        List<OrderItemEvent> items
) {
}