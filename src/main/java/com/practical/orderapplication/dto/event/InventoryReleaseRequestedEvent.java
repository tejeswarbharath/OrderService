package com.practical.orderapplication.dto.event;

import java.time.Instant;
import java.util.UUID;

public record InventoryReleaseRequestedEvent(
        UUID eventId,
        int eventVersion,
        Long orderId,
        Long paymentId,
        String reason,
        Instant occurredAt
) {}