package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.OrderCreatedEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

@Component
public class OrderEventKafkaPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OrderEventKafkaPublisher.class);

    private static final String TOPIC =
            "orders-lifecycle-topic";

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    public OrderEventKafkaPublisher(
            KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate) {

        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = AFTER_COMMIT)
    public void publishOrderCreatedEvent(OrderCreatedEvent event) {

        kafkaTemplate.send(
                TOPIC,
                event.orderId().toString(),
                event
        ).whenComplete((result, exception) -> {

            if (exception != null) {

                log.error(
                        "Failed to publish order event: {}",
                        event.orderId(),
                        exception
                );

            } else {

                log.info(
                        "Order event published successfully. Order ID: {}",
                        event.orderId()
                );
            }
        });
    }
}