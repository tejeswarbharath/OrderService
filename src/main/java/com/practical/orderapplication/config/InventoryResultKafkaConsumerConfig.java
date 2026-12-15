package com.practical.orderapplication.config;

import com.practical.orderapplication.dto.event.InventoryReservationResultEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.beans.factory.annotation.Value;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class InventoryResultKafkaConsumerConfig {

    @Bean
    public ConsumerFactory<String, InventoryReservationResultEvent>
    inventoryResultConsumerFactory(
            @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
            String bootstrapServers) {

        Map<String, Object> properties = new HashMap<>();

        properties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "order-inventory-result-group"
        );

        return new DefaultKafkaConsumerFactory<>(
                properties,
                new StringDeserializer(),
                new JacksonJsonDeserializer<>(
                        InventoryReservationResultEvent.class
                ).ignoreTypeHeaders()
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String, InventoryReservationResultEvent>
    inventoryResultKafkaListenerContainerFactory(
            ConsumerFactory<String, InventoryReservationResultEvent>
                    inventoryResultConsumerFactory) {

        ConcurrentKafkaListenerContainerFactory<
                String, InventoryReservationResultEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(inventoryResultConsumerFactory);

        return factory;
    }
}