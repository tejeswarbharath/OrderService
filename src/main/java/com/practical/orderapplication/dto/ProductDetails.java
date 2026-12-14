package com.practical.orderapplication.dto;

import java.math.BigDecimal;

public record ProductDetails(
        Long productId,
        String productName,
        BigDecimal unitPrice,
        boolean active
) {}