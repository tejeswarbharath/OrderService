package com.practical.orderapplication.config;

import com.practical.orderapplication.dto.event.PaymentRequestedEvent;
import com.practical.orderapplication.dto.event.InventoryReleaseRequestedEvent;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class SagaKafkaProducerConfig {

    private Map<String, Object> producerProperties() {

        Map<String, Object> properties = new HashMap<>();

        properties.put(
                "bootstrap.servers",
                "localhost:9092"
        );

        return properties;
    }

    @Bean
    public ProducerFactory<String, PaymentRequestedEvent>
    paymentRequestedProducerFactory() {

        return new DefaultKafkaProducerFactory<>(
                producerProperties(),
                new StringSerializer(),
                new JacksonJsonSerializer<PaymentRequestedEvent>()
                        .noTypeInfo()
        );
    }

    @Bean
    public KafkaTemplate<String, PaymentRequestedEvent>
    paymentRequestedKafkaTemplate() {

        return new KafkaTemplate<>(
                paymentRequestedProducerFactory()
        );
    }

    @Bean
    public ProducerFactory<String, InventoryReleaseRequestedEvent>
    inventoryReleaseRequestedProducerFactory() {

        return new DefaultKafkaProducerFactory<>(
                producerProperties(),
                new StringSerializer(),
                new JacksonJsonSerializer<InventoryReleaseRequestedEvent>()
                        .noTypeInfo()
        );
    }

    @Bean
    public KafkaTemplate<String, InventoryReleaseRequestedEvent>
    inventoryReleaseRequestedKafkaTemplate() {

        return new KafkaTemplate<>(
                inventoryReleaseRequestedProducerFactory()
        );
    }
}