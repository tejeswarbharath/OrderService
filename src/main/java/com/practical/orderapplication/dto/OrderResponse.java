package com.practical.orderapplication.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(

        Long orderId,
        String customerId,
        BigDecimal totalPrice,
        String status,
        List<OrderItemResponse> items

) {}