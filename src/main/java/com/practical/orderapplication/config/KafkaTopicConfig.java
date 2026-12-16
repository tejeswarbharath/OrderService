package com.practical.orderapplication.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic ordersTopic() {
        return TopicBuilder.name("orders-lifecycle-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inventoryReservationResultsTopic() {
        return TopicBuilder
                .name("inventory-reservation-results-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic paymentRequestsTopic() {
        return TopicBuilder.name("payment-requests-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic paymentResultsTopic() {
        return TopicBuilder.name("payment-results-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inventoryReleaseRequestsTopic() {
        return TopicBuilder
                .name("inventory-release-requests-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inventoryReleaseResultsTopic() {
        return TopicBuilder
                .name("inventory-release-results-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }
}