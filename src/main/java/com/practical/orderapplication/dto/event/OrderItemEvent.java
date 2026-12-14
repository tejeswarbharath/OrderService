package com.practical.orderapplication.dto.event;

public record OrderItemEvent(
        Long productId,
        int quantity
) {
}