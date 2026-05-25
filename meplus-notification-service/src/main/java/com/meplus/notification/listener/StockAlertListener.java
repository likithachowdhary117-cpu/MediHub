package com.meplus.notification.listener;

import com.meplus.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockAlertListener {

    private final NotificationService notificationService;

    @KafkaListener(topics = "alerts.low-stock", groupId = "notification-group")
    public void handleLowStock(String message) {
        log.warn("LOW STOCK: {}", message);
        notificationService.createAndBroadcast("LOW_STOCK", "Low Stock Alert", message, "ADMIN");
        notificationService.createAndBroadcast("LOW_STOCK", "Low Stock Alert", message, "PHARMACIST");
    }

    @KafkaListener(topics = "alerts.expiry", groupId = "notification-group")
    public void handleExpiryAlert(String message) {
        log.warn("EXPIRY ALERT: {}", message);
        notificationService.createAndBroadcast("EXPIRY_ALERT", "Expiry Alert", message, "ADMIN");
        notificationService.createAndBroadcast("EXPIRY_ALERT", "Expiry Alert", message, "PHARMACIST");
    }

    @KafkaListener(topics = "alerts.batch-depletion", groupId = "notification-group")
    public void handleBatchDepleted(String message) {
        log.info("BATCH DEPLETED: {}", message);
        notificationService.createAndBroadcast("BATCH_DEPLETED", "Batch Depleted", message, "ADMIN");
    }
}
