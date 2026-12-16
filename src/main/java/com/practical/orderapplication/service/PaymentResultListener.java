package com.practical.orderapplication.service;

import com.practical.orderapplication.dto.event.PaymentResultEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class PaymentResultListener {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentResultListener.class);

    private final OrderPaymentResultService paymentResultService;

    public PaymentResultListener(
            OrderPaymentResultService paymentResultService) {

        this.paymentResultService = paymentResultService;
    }

    @KafkaListener(
            topics = "payment-results-topic",
            groupId = "order-payment-result-group",
            containerFactory =
                    "paymentResultKafkaListenerContainerFactory"
    )
    public void consumePaymentResult(PaymentResultEvent event) {

        log.info(
                "Payment result received. Order: {}, Status: {}",
                event.orderId(),
                event.status()
        );

        paymentResultService.processPaymentResult(event);
    }
}