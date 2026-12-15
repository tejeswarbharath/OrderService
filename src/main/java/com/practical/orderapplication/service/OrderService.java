package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.CreateOrderRequest;
import com.practical.orderapplication.dto.OrderResponse;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request);

    OrderResponse getOrder(Long orderId);

}