package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.OrderCreatedEvent;
import com.practical.orderapplication.outbox.ClaimedOutboxEvent;
import com.practical.orderapplication.outbox.OutboxClaimService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisher.class);

    private static final String TOPIC =
            "orders-lifecycle-topic";

    private final OutboxClaimService claimService;

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    private final JsonMapper jsonMapper;

    @Value("${outbox.batch-size:50}")
    private int batchSize;

    @Value("${outbox.lease-seconds:60}")
    private int leaseSeconds;

    @Value("${outbox.max-attempts:10}")
    private int maxAttempts;

    public OutboxPublisher(
            OutboxClaimService claimService,
            KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate,
            JsonMapper jsonMapper) {

        this.claimService = claimService;
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
    }

    @Scheduled(
            fixedDelayString = "${outbox.poll-interval-ms:1000}"
    )
    public void publishPendingEvents() {

        List<ClaimedOutboxEvent> events =
                claimService.claimBatch(batchSize, leaseSeconds);

        for (ClaimedOutboxEvent event : events) {

            publishEvent(event);
        }
    }


    private void publishEvent(ClaimedOutboxEvent outboxEvent) {

        OrderCreatedEvent event;

        // STEP 1: Deserialize the stored JSON.
        try {

            event = jsonMapper.readValue(
                    outboxEvent.payload(),
                    OrderCreatedEvent.class
            );

        } catch (Exception exception) {

            scheduleRetry(outboxEvent, exception);
            return;
        }

        // STEP 2: Publish to Kafka.
        try {

            kafkaTemplate.send(
                    TOPIC,
                    outboxEvent.aggregateId(),
                    event
            ).get(10, TimeUnit.SECONDS);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            scheduleRetry(outboxEvent, exception);
            return;

        } catch (Exception exception) {

            scheduleRetry(outboxEvent, exception);
            return;
        }

        // STEP 3: Kafka acknowledged the event.
        // Update the Outbox independently.
        try {

            claimService.markPublished(outboxEvent);

            log.info(
                    "Outbox event published. Event ID: {}, Order ID: {}",
                    outboxEvent.id(),
                    outboxEvent.aggregateId()
            );

        } catch (Exception exception) {

            // Do NOT immediately mark this as a Kafka failure.
            // The event may already be in Kafka.
            // Let the claim lease expire if the DB update cannot succeed.

            log.error(
                    "Kafka acknowledged event {}, but Outbox status update failed. "
                            + "It may be published again after lease expiration.",
                    outboxEvent.id(),
                    exception
            );
        }
    }

    private void scheduleRetry(
            ClaimedOutboxEvent event,
            Exception exception) {

        try {

            claimService.markForRetry(
                    event,
                    exception,
                    maxAttempts
            );

        } catch (Exception stateException) {

            log.error(
                    "Failed to schedule Outbox retry for event {}. "
                            + "The claim lease will permit recovery.",
                    event.id(),
                    stateException
            );
        }
    }

}