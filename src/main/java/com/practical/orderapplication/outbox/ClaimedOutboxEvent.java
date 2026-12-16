package com.practical.orderapplication.outbox;

import java.util.UUID;

public record ClaimedOutboxEvent(
        UUID id,
        String aggregateId,
        String payload,
        int attempts,
        UUID lockToken
) {}