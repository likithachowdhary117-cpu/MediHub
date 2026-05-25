package com.meplus.inventory.service;

import com.meplus.inventory.model.*;
import com.meplus.inventory.repository.BatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExpiryAlertScheduler {
    private final BatchRepository batchRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.expiry-warning-days:30}")
    private int warningDays;

    // Runs every day at 8 AM
    @Scheduled(cron = "0 0 8 * * *")
    public void checkExpiryDates() {
        LocalDate today = LocalDate.now();
        LocalDate warningDate = today.plusDays(warningDays);

        // Block expired medicines
        List<Batch> expired = batchRepository.findExpiredBatches(today);
        for (Batch batch : expired) {
            batch.setStatus(BatchStatus.EXPIRED);
            batchRepository.save(batch);
            kafkaTemplate.send("alerts.expiry",
                    "EXPIRED: Batch " + batch.getBatchNumber() + " (" + batch.getMedicine().getName() + ") has expired on " + batch.getExpiryDate());
            log.warn("Blocked expired batch: {} for medicine: {}", batch.getBatchNumber(), batch.getMedicine().getName());
        }

        // Warn about soon-to-expire
        List<Batch> warning = batchRepository.findBatchesExpiringBefore(warningDate);
        for (Batch batch : warning) {
            if (batch.getStatus() == BatchStatus.ACTIVE) {
                kafkaTemplate.send("alerts.expiry",
                        "WARNING: Batch " + batch.getBatchNumber() + " (" + batch.getMedicine().getName() + ") expires on " + batch.getExpiryDate());
                log.warn("Near expiry batch: {} expires: {}", batch.getBatchNumber(), batch.getExpiryDate());
            }
        }
    }
}
