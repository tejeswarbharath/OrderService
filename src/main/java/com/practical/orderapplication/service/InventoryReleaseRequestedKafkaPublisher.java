package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.InventoryReleaseRequestedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import java.util.concurrent.TimeUnit;
import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

@Component
public class InventoryReleaseRequestedKafkaPublisher {

    private static final String TOPIC =
            "inventory-release-requests-topic";

    private final KafkaTemplate<
            String, InventoryReleaseRequestedEvent> kafkaTemplate;

    public InventoryReleaseRequestedKafkaPublisher(
            KafkaTemplate<
                    String, InventoryReleaseRequestedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = AFTER_COMMIT)
    public void publishInventoryReleaseRequestedEvent(
            InventoryReleaseRequestedEvent event) throws Exception {

        kafkaTemplate.send(
                TOPIC,
                event.orderId().toString(),
                event
        ).get(10, TimeUnit.SECONDS);
    }
}