package com.meplus.inventory.service;

import com.meplus.inventory.dto.ReservationResponseDto;
import com.meplus.inventory.dto.StockAllocationDto;
import com.meplus.inventory.event.BatchDepletedEvent;
import com.meplus.inventory.event.ExpiryAlertEvent;
import com.meplus.inventory.event.LowStockEvent;
import com.meplus.inventory.model.BatchInventory;
import com.meplus.inventory.model.Medicine;
import com.meplus.inventory.repository.BatchInventoryRepository;
import com.meplus.inventory.repository.MedicineRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FEFOInventoryService {

    private final BatchInventoryRepository batchRepository;
    private final MedicineRepository medicineRepository;
    private final AlertPublisher alertPublisher;

    @Transactional
    public ReservationResponseDto reserveStock(Long branchId, Long medicineId, Integer requestedQty) {
        log.info("Request to reserve {} units of medicine ID {} at branch ID {}", requestedQty, medicineId, branchId);
        
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new RuntimeException("Medicine not found"));

        // Fetch active batches with quantity > 0, ordered by expiry date (FEFO) - locked pessimistically
        List<BatchInventory> activeBatches = batchRepository
                .findForUpdateByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
                        branchId, medicineId, BatchInventory.BatchStatus.ACTIVE, 0);

        int totalAvailable = activeBatches.stream().mapToInt(BatchInventory::getQuantity).sum();
        if (totalAvailable < requestedQty) {
            throw new RuntimeException("Insufficient stock for medicine: " + medicine.getName() + 
                    ". Requested: " + requestedQty + ", Available: " + totalAvailable);
        }

        List<StockAllocationDto> allocations = new ArrayList<>();
        int remainingToReserve = requestedQty;
        StringBuilder warningBuilder = new StringBuilder();

        for (BatchInventory batch : activeBatches) {
            if (remainingToReserve <= 0) break;

            // Check if batch is expired but wasn't updated in db yet
            if (batch.getExpiryDate().isBefore(LocalDate.now())) {
                batch.setStatus(BatchInventory.BatchStatus.EXPIRED);
                batchRepository.save(batch);
                alertPublisher.publishExpiryAlert(ExpiryAlertEvent.builder()
                        .branchId(branchId)
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(batch.getBatchNumber())
                        .expiryDate(batch.getExpiryDate())
                        .daysRemaining(0L)
                        .alertType("EXPIRED")
                        .build());
                continue; // Skip expired batch
            }

            int allocateFromThisBatch = Math.min(remainingToReserve, batch.getQuantity());
            
            // Adjust batch stock
            batch.setQuantity(batch.getQuantity() - allocateFromThisBatch);
            batch.setReservedQuantity(batch.getReservedQuantity() + allocateFromThisBatch);
            
            allocations.add(new StockAllocationDto(batch.getBatchNumber(), allocateFromThisBatch));
            remainingToReserve -= allocateFromThisBatch;

            // Expiry checks for warning message (e.g. within 30 days)
            long daysToExpiry = ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiryDate());
            if (daysToExpiry <= 30) {
                if (warningBuilder.length() > 0) warningBuilder.append("; ");
                warningBuilder.append("Batch ").append(batch.getBatchNumber())
                        .append(" near expiry: ").append(daysToExpiry).append(" days remaining");
                
                // Publish near expiry event
                alertPublisher.publishExpiryAlert(ExpiryAlertEvent.builder()
                        .branchId(branchId)
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(batch.getBatchNumber())
                        .expiryDate(batch.getExpiryDate())
                        .daysRemaining(daysToExpiry)
                        .alertType("NEAR_EXPIRY")
                        .build());
            }

            // Check depletion trigger
            if (batch.getQuantity() == 0) {
                alertPublisher.publishBatchDepleted(BatchDepletedEvent.builder()
                        .branchId(branchId)
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(batch.getBatchNumber())
                        .build());
            }

            batchRepository.save(batch);
        }

        if (remainingToReserve > 0) {
            throw new RuntimeException("Could not allocate entire reservation due to expired batches filter.");
        }

        // Post-reservation low-stock alert check
        checkAndPublishLowStock(branchId, medicine);

        return ReservationResponseDto.builder()
                .medicineId(medicineId)
                .medicineName(medicine.getName())
                .branchId(branchId)
                .totalReserved(requestedQty)
                .allocations(allocations)
                .warning(warningBuilder.length() > 0 ? warningBuilder.toString() : null)
                .build();
    }

    @Transactional
    public void releaseStock(Long branchId, Long medicineId, List<StockAllocationDto> allocations) {
        log.info("Releasing reserved stock for medicine ID {} at branch ID {}", medicineId, branchId);
        for (StockAllocationDto alloc : allocations) {
            BatchInventory batch = batchRepository.findByBranchIdAndMedicineIdAndBatchNumber(branchId, medicineId, alloc.getBatchNumber())
                    .orElseThrow(() -> new RuntimeException("Batch not found during release: " + alloc.getBatchNumber()));
            
            // Refund reservation
            int releaseQty = Math.min(alloc.getQuantity(), batch.getReservedQuantity());
            batch.setReservedQuantity(batch.getReservedQuantity() - releaseQty);
            batch.setQuantity(batch.getQuantity() + releaseQty);
            batchRepository.save(batch);
        }
    }

    @Transactional
    public void confirmDeduction(Long branchId, Long medicineId, List<StockAllocationDto> allocations) {
        log.info("Confirming deduction of reserved stock (finalizing sale) for medicine ID {} at branch ID {}", medicineId, branchId);
        for (StockAllocationDto alloc : allocations) {
            BatchInventory batch = batchRepository.findByBranchIdAndMedicineIdAndBatchNumber(branchId, medicineId, alloc.getBatchNumber())
                    .orElseThrow(() -> new RuntimeException("Batch not found during confirmation: " + alloc.getBatchNumber()));

            int deductQty = Math.min(alloc.getQuantity(), batch.getReservedQuantity());
            batch.setReservedQuantity(batch.getReservedQuantity() - deductQty);
            batchRepository.save(batch);
        }
    }

    @Transactional
    public ReservationResponseDto directSale(Long branchId, Long medicineId, Integer requestedQty) {
        log.info("Direct sale of {} units of medicine ID {} at branch ID {}", requestedQty, medicineId, branchId);
        
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new RuntimeException("Medicine not found"));

        List<BatchInventory> activeBatches = batchRepository
                .findForUpdateByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
                        branchId, medicineId, BatchInventory.BatchStatus.ACTIVE, 0);

        int totalAvailable = activeBatches.stream().mapToInt(BatchInventory::getQuantity).sum();
        if (totalAvailable < requestedQty) {
            throw new RuntimeException("Insufficient stock for sale of: " + medicine.getName() + 
                    ". Requested: " + requestedQty + ", Available: " + totalAvailable);
        }

        List<StockAllocationDto> allocations = new ArrayList<>();
        int remainingToDeduct = requestedQty;
        StringBuilder warningBuilder = new StringBuilder();

        for (BatchInventory batch : activeBatches) {
            if (remainingToDeduct <= 0) break;

            if (batch.getExpiryDate().isBefore(LocalDate.now())) {
                batch.setStatus(BatchInventory.BatchStatus.EXPIRED);
                batchRepository.save(batch);
                alertPublisher.publishExpiryAlert(ExpiryAlertEvent.builder()
                        .branchId(branchId)
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(batch.getBatchNumber())
                        .expiryDate(batch.getExpiryDate())
                        .daysRemaining(0L)
                        .alertType("EXPIRED")
                        .build());
                continue;
            }

            int deductFromThisBatch = Math.min(remainingToDeduct, batch.getQuantity());
            batch.setQuantity(batch.getQuantity() - deductFromThisBatch);
            
            allocations.add(new StockAllocationDto(batch.getBatchNumber(), deductFromThisBatch));
            remainingToDeduct -= deductFromThisBatch;

            long daysToExpiry = ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiryDate());
            if (daysToExpiry <= 30) {
                if (warningBuilder.length() > 0) warningBuilder.append("; ");
                warningBuilder.append("Batch ").append(batch.getBatchNumber())
                        .append(" near expiry: ").append(daysToExpiry).append(" days remaining");
                
                alertPublisher.publishExpiryAlert(ExpiryAlertEvent.builder()
                        .branchId(branchId)
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(batch.getBatchNumber())
                        .expiryDate(batch.getExpiryDate())
                        .daysRemaining(daysToExpiry)
                        .alertType("NEAR_EXPIRY")
                        .build());
            }

            if (batch.getQuantity() == 0) {
                alertPublisher.publishBatchDepleted(BatchDepletedEvent.builder()
                        .branchId(branchId)
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(batch.getBatchNumber())
                        .build());
            }

            batchRepository.save(batch);
        }

        checkAndPublishLowStock(branchId, medicine);

        return ReservationResponseDto.builder()
                .medicineId(medicineId)
                .medicineName(medicine.getName())
                .branchId(branchId)
                .totalReserved(requestedQty)
                .allocations(allocations)
                .warning(warningBuilder.length() > 0 ? warningBuilder.toString() : null)
                .build();
    }

    private void checkAndPublishLowStock(Long branchId, Medicine medicine) {
        List<BatchInventory> activeBatches = batchRepository
                .findByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
                        branchId, medicine.getId(), BatchInventory.BatchStatus.ACTIVE, 0);

        int currentTotalAvailable = activeBatches.stream().mapToInt(BatchInventory::getQuantity).sum();
        if (currentTotalAvailable < medicine.getReorderThreshold()) {
            alertPublisher.publishLowStock(LowStockEvent.builder()
                    .branchId(branchId)
                    .medicineId(medicine.getId())
                    .medicineName(medicine.getName())
                    .currentStock(currentTotalAvailable)
                    .threshold(medicine.getReorderThreshold())
                    .suggestedReorderQuantity(medicine.getReorderThreshold() * 3)
                    .build());
        }
    }

    // Cron job running daily at midnight to scan and mark expired items
    @Scheduled(cron = "0 0 0 * * ?")
    @Transactional
    public void runDailyExpiryScan() {
        log.info("Running scheduled daily medicine expiry check...");
        List<BatchInventory> activeBatches = batchRepository.findAll().stream()
                .filter(b -> b.getStatus() == BatchInventory.BatchStatus.ACTIVE)
                .toList();

        LocalDate today = LocalDate.now();
        for (BatchInventory batch : activeBatches) {
            Medicine med = medicineRepository.findById(batch.getMedicineId()).orElse(null);
            String medName = med != null ? med.getName() : "Unknown";

            if (batch.getExpiryDate().isBefore(today) || batch.getExpiryDate().isEqual(today)) {
                log.warn("Batch {} of medicine {} is EXPIRED!", batch.getBatchNumber(), medName);
                batch.setStatus(BatchInventory.BatchStatus.EXPIRED);
                batchRepository.save(batch);

                alertPublisher.publishExpiryAlert(ExpiryAlertEvent.builder()
                        .branchId(batch.getBranchId())
                        .medicineId(batch.getMedicineId())
                        .medicineName(medName)
                        .batchNumber(batch.getBatchNumber())
                        .expiryDate(batch.getExpiryDate())
                        .daysRemaining(0L)
                        .alertType("EXPIRED")
                        .build());
            } else {
                long daysToExpiry = ChronoUnit.DAYS.between(today, batch.getExpiryDate());
                if (daysToExpiry <= 30) {
                    alertPublisher.publishExpiryAlert(ExpiryAlertEvent.builder()
                            .branchId(batch.getBranchId())
                            .medicineId(batch.getMedicineId())
                            .medicineName(medName)
                            .batchNumber(batch.getBatchNumber())
                            .expiryDate(batch.getExpiryDate())
                            .daysRemaining(daysToExpiry)
                            .alertType("NEAR_EXPIRY")
                            .build());
                }
            }
        }
    }
}
