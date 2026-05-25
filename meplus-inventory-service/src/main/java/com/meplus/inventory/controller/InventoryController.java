package com.meplus.inventory.controller;

import com.meplus.inventory.dto.ReservationResponseDto;
import com.meplus.inventory.dto.StockAllocationDto;
import com.meplus.inventory.model.BatchInventory;
import com.meplus.inventory.model.BranchStockTransfer;
import com.meplus.inventory.repository.BatchInventoryRepository;
import com.meplus.inventory.service.FEFOInventoryService;
import com.meplus.inventory.service.StockTransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final BatchInventoryRepository batchRepository;
    private final FEFOInventoryService fefoService;
    private final StockTransferService transferService;

    @PostMapping("/batches")
    public ResponseEntity<BatchInventory> createBatch(@RequestBody BatchInventory batch) {
        return ResponseEntity.ok(batchRepository.save(batch));
    }

    @GetMapping("/branches/{branchId}")
    public ResponseEntity<List<BatchInventory>> getBranchInventory(@PathVariable Long branchId) {
        return ResponseEntity.ok(batchRepository.findByBranchId(branchId));
    }

    @GetMapping("/centralized")
    public ResponseEntity<List<BatchInventory>> getCentralizedInventory() {
        return ResponseEntity.ok(batchRepository.findAll());
    }

    // Reservation internal API mappings
    @PostMapping("/reserve")
    public ResponseEntity<ReservationResponseDto> reserve(@RequestParam Long branchId, 
                                                          @RequestParam Long medicineId, 
                                                          @RequestParam Integer quantity) {
        return ResponseEntity.ok(fefoService.reserveStock(branchId, medicineId, quantity));
    }

    @PostMapping("/release")
    public ResponseEntity<Void> release(@RequestParam Long branchId, 
                                        @RequestParam Long medicineId, 
                                        @RequestBody List<StockAllocationDto> allocations) {
        fefoService.releaseStock(branchId, medicineId, allocations);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/confirm")
    public ResponseEntity<Void> confirm(@RequestParam Long branchId, 
                                        @RequestParam Long medicineId, 
                                        @RequestBody List<StockAllocationDto> allocations) {
        fefoService.confirmDeduction(branchId, medicineId, allocations);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/sale")
    public ResponseEntity<ReservationResponseDto> directSale(@RequestParam Long branchId, 
                                                             @RequestParam Long medicineId, 
                                                             @RequestParam Integer quantity) {
        return ResponseEntity.ok(fefoService.directSale(branchId, medicineId, quantity));
    }

    // Inter-branch stock transfers
    @PostMapping("/transfers")
    public ResponseEntity<List<BranchStockTransfer>> initiateTransfer(@RequestParam Long sourceBranchId,
                                                                      @RequestParam Long targetBranchId,
                                                                      @RequestParam Long medicineId,
                                                                      @RequestParam Integer quantity) {
        return ResponseEntity.ok(transferService.initiateTransfer(sourceBranchId, targetBranchId, medicineId, quantity));
    }

    @PostMapping("/transfers/{transferId}/complete")
    public ResponseEntity<BranchStockTransfer> completeTransfer(@PathVariable Long transferId) {
        return ResponseEntity.ok(transferService.completeTransfer(transferId));
    }

    @PostMapping("/transfers/{transferId}/cancel")
    public ResponseEntity<BranchStockTransfer> cancelTransfer(@PathVariable Long transferId) {
        return ResponseEntity.ok(transferService.cancelTransfer(transferId));
    }
}
