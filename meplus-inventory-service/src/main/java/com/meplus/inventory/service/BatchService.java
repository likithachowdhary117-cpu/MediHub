package com.meplus.inventory.service;

import com.meplus.inventory.dto.BatchDto;
import com.meplus.inventory.model.*;
import com.meplus.inventory.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BatchService {
    private final BatchRepository batchRepository;
    private final MedicineRepository medicineRepository;
    private final SupplierRepository supplierRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public BatchDto addBatch(BatchDto dto) {
        Medicine medicine = medicineRepository.findById(dto.getMedicineId())
                .orElseThrow(() -> new RuntimeException("Medicine not found"));
        Supplier supplier = dto.getSupplierId() != null ?
                supplierRepository.findById(dto.getSupplierId()).orElse(null) : null;
        Batch batch = Batch.builder()
                .batchNumber(dto.getBatchNumber()).medicine(medicine)
                .manufacturingDate(dto.getManufacturingDate()).expiryDate(dto.getExpiryDate())
                .quantity(dto.getQuantity()).remainingQuantity(dto.getQuantity())
                .purchasePrice(dto.getPurchasePrice()).sellingPrice(dto.getSellingPrice())
                .status(BatchStatus.ACTIVE).supplier(supplier)
                .receivedDate(LocalDate.now()).build();
        return toDto(batchRepository.save(batch));
    }

    // FEFO: returns the first batch to dispense for a medicine
    public BatchDto getNextFEFOBatch(Long medicineId) {
        List<Batch> batches = batchRepository.findActiveBatchesByMedicineFEFO(medicineId);
        if (batches.isEmpty()) throw new RuntimeException("No active batch available");
        Batch first = batches.get(0);
        LocalDate today = LocalDate.now();
        if (first.getExpiryDate().isBefore(today)) {
            first.setStatus(BatchStatus.EXPIRED);
            batchRepository.save(first);
            throw new RuntimeException("SALE BLOCKED: Medicine expired");
        }
        long daysLeft = ChronoUnit.DAYS.between(today, first.getExpiryDate());
        if (daysLeft <= 5) {
            // Warning but still dispense
        }
        return toDto(first);
    }

    @Transactional
    public void dispenseFromBatch(Long batchId, int quantity) {
        Batch batch = batchRepository.findById(batchId).orElseThrow();
        if (batch.getRemainingQuantity() < quantity)
            throw new RuntimeException("Insufficient stock in batch");
        batch.setRemainingQuantity(batch.getRemainingQuantity() - quantity);
        if (batch.getRemainingQuantity() == 0) {
            batch.setStatus(BatchStatus.DEPLETED);
            // Notify admin that batch is depleted
            kafkaTemplate.send("alerts.batch-depletion",
                    "Batch " + batch.getBatchNumber() + " for " + batch.getMedicine().getName() + " is now DEPLETED");
        }
        // Check low stock across all batches for this medicine
        int totalRemaining = batchRepository.findActiveBatchesByMedicineFEFO(batch.getMedicine().getId())
                .stream().mapToInt(Batch::getRemainingQuantity).sum();
        if (totalRemaining <= batch.getMedicine().getLowStockThreshold()) {
            kafkaTemplate.send("alerts.low-stock",
                    "LOW STOCK ALERT: " + batch.getMedicine().getName() + " has only " + totalRemaining + " units remaining");
        }
        batchRepository.save(batch);
    }

    public List<BatchDto> getAllBatchesForMedicine(Long medicineId) {
        return batchRepository.findByMedicineId(medicineId).stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<BatchDto> getExpiringBatches(int warningDays) {
        LocalDate warningDate = LocalDate.now().plusDays(warningDays);
        return batchRepository.findBatchesExpiringBefore(warningDate).stream().map(this::toDto).collect(Collectors.toList());
    }

    private BatchDto toDto(Batch b) {
        long daysUntilExpiry = ChronoUnit.DAYS.between(LocalDate.now(), b.getExpiryDate());
        return BatchDto.builder()
                .id(b.getId()).batchNumber(b.getBatchNumber())
                .medicineId(b.getMedicine().getId()).medicineName(b.getMedicine().getName())
                .manufacturingDate(b.getManufacturingDate()).expiryDate(b.getExpiryDate())
                .quantity(b.getQuantity()).remainingQuantity(b.getRemainingQuantity())
                .purchasePrice(b.getPurchasePrice()).sellingPrice(b.getSellingPrice())
                .status(b.getStatus().name())
                .supplierId(b.getSupplier() != null ? b.getSupplier().getId() : null)
                .supplierName(b.getSupplier() != null ? b.getSupplier().getName() : null)
                .receivedDate(b.getReceivedDate()).daysUntilExpiry(daysUntilExpiry).build();
    }
}
