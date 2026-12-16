package com.practical.orderapplication.dto.event;

import java.time.Instant;
import java.util.UUID;

public record PaymentResultEvent(
        UUID correlationId,
        int eventVersion,
        Long orderId,
        Long paymentId,
        String status,
        String reason,
        Instant occurredAt
) {}