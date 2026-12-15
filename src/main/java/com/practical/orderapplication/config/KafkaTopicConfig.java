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
                .partitions(3) // Allows up to 3 consumers to process in parallel
                .replicas(1)   // Use 1 for local development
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
}
