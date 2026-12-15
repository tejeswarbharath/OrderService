package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.InventoryReservationResultEvent;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class InventoryReservationResultListener {

    private final OrderInventoryResultService resultService;

    public InventoryReservationResultListener(
            OrderInventoryResultService resultService) {

        this.resultService = resultService;
    }

    @KafkaListener(
            topics = "inventory-reservation-results-topic",
            groupId = "order-inventory-result-group",
            containerFactory =
                    "inventoryResultKafkaListenerContainerFactory"
    )
    public void consumeInventoryResult(
            InventoryReservationResultEvent event) {

        System.out.println(
                "Received Inventory Result for Order: "
                        + event.orderId()
        );

        System.out.println(
                "Inventory status: " + event.status()
        );

        resultService.processInventoryResult(event);
    }
}