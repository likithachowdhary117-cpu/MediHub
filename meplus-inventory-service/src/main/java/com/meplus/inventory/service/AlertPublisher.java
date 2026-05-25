package com.meplus.inventory.service;

import com.meplus.inventory.event.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AlertPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishLowStock(LowStockEvent event) {
        log.info("Publishing Low Stock Alert for medicine: {}", event.getMedicineName());
        kafkaTemplate.send("alerts.low-stock", event);
    }

    public void publishBatchDepleted(BatchDepletedEvent event) {
        log.info("Publishing Batch Depleted Alert for batch: {}", event.getBatchNumber());
        kafkaTemplate.send("alerts.batch-depletion", event);
    }

    public void publishExpiryAlert(ExpiryAlertEvent event) {
        log.info("Publishing Expiry Alert (type: {}) for batch: {}", event.getAlertType(), event.getBatchNumber());
        kafkaTemplate.send("alerts.expiry", event);
    }
}
