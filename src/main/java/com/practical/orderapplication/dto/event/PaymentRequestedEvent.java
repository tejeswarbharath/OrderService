package com.practical.orderapplication.dto.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentRequestedEvent(
        UUID eventId,
        int eventVersion,
        Long orderId,
        String customerId,
        BigDecimal amount,
        Instant occurredAt
) {}