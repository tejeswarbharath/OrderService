package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.PaymentRequestedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import java.util.concurrent.TimeUnit;
import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

@Component
public class PaymentRequestedKafkaPublisher {

    private static final String TOPIC = "payment-requests-topic";

    private final KafkaTemplate<String, PaymentRequestedEvent> kafkaTemplate;

    public PaymentRequestedKafkaPublisher(
            KafkaTemplate<String, PaymentRequestedEvent> kafkaTemplate) {

        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = AFTER_COMMIT)
    public void publishPaymentRequestedEvent(
            PaymentRequestedEvent event) throws Exception {

        kafkaTemplate.send(
                TOPIC,
                event.orderId().toString(),
                event
        ).get(10, TimeUnit.SECONDS);
    }
}