package com.meplus.inventory.service;

import com.meplus.inventory.model.*;
import com.meplus.inventory.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockTransferService {

    private final BranchStockTransferRepository transferRepository;
    private final BatchInventoryRepository batchRepository;
    private final FEFOInventoryService fefoService;

    @Transactional
    public List<BranchStockTransfer> initiateTransfer(Long sourceBranchId, Long targetBranchId, Long medicineId, Integer quantity) {
        log.info("Initiating transfer of {} units of medicine ID {} from branch {} to branch {}", quantity, medicineId, sourceBranchId, targetBranchId);
        
        // Use FEFO logic to select and deduct stock from source branch
        var allocationResponse = fefoService.directSale(sourceBranchId, medicineId, quantity);

        List<BranchStockTransfer> transfers = allocationResponse.getAllocations().stream().map(alloc -> {
            BranchStockTransfer transfer = BranchStockTransfer.builder()
                    .sourceBranchId(sourceBranchId)
                    .targetBranchId(targetBranchId)
                    .medicineId(medicineId)
                    .batchNumber(alloc.getBatchNumber())
                    .quantity(alloc.getQuantity())
                    .status(BranchStockTransfer.TransferStatus.IN_TRANSIT)
                    .transferDate(LocalDate.now())
                    .build();
            return transferRepository.save(transfer);
        }).toList();

        return transfers;
    }

    @Transactional
    public BranchStockTransfer completeTransfer(Long transferId) {
        log.info("Completing transfer ID {}", transferId);
        BranchStockTransfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        if (transfer.getStatus() != BranchStockTransfer.TransferStatus.IN_TRANSIT) {
            throw new RuntimeException("Transfer is not in IN_TRANSIT status");
        }

        // Get details of source batch to duplicate configurations
        BatchInventory sourceBatch = batchRepository
                .findByBranchIdAndMedicineIdAndBatchNumber(transfer.getSourceBranchId(), transfer.getMedicineId(), transfer.getBatchNumber())
                .orElseThrow(() -> new RuntimeException("Original source batch details not found: " + transfer.getBatchNumber()));

        // Add stock to target branch
        var targetBatchOpt = batchRepository.findByBranchIdAndMedicineIdAndBatchNumber(
                transfer.getTargetBranchId(), transfer.getMedicineId(), transfer.getBatchNumber());

        if (targetBatchOpt.isPresent()) {
            BatchInventory targetBatch = targetBatchOpt.get();
            targetBatch.setQuantity(targetBatch.getQuantity() + transfer.getQuantity());
            batchRepository.save(targetBatch);
        } else {
            // Create a new batch representation for the target branch
            BatchInventory newBatch = BatchInventory.builder()
                    .branchId(transfer.getTargetBranchId())
                    .medicineId(transfer.getMedicineId())
                    .batchNumber(transfer.getBatchNumber())
                    .quantity(transfer.getQuantity())
                    .expiryDate(sourceBatch.getExpiryDate())
                    .supplier(sourceBatch.getSupplier())
                    .purchaseDate(sourceBatch.getPurchaseDate())
                    .status(BatchInventory.BatchStatus.ACTIVE)
                    .build();
            batchRepository.save(newBatch);
        }

        transfer.setStatus(BranchStockTransfer.TransferStatus.RECEIVED);
        transfer.setReceiptDate(LocalDate.now());
        return transferRepository.save(transfer);
    }

    @Transactional
    public BranchStockTransfer cancelTransfer(Long transferId) {
        log.info("Cancelling transfer ID {}", transferId);
        BranchStockTransfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        if (transfer.getStatus() != BranchStockTransfer.TransferStatus.IN_TRANSIT) {
            throw new RuntimeException("Only IN_TRANSIT transfers can be cancelled");
        }

        // Restore stock to source branch batch
        BatchInventory sourceBatch = batchRepository
                .findByBranchIdAndMedicineIdAndBatchNumber(transfer.getSourceBranchId(), transfer.getMedicineId(), transfer.getBatchNumber())
                .orElseThrow(() -> new RuntimeException("Source batch not found for rollback: " + transfer.getBatchNumber()));

        sourceBatch.setQuantity(sourceBatch.getQuantity() + transfer.getQuantity());
        batchRepository.save(sourceBatch);

        transfer.setStatus(BranchStockTransfer.TransferStatus.CANCELLED);
        return transferRepository.save(transfer);
    }
}
