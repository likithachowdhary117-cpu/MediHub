package com.meplus.inventory.controller;

import com.meplus.inventory.dto.BatchDto;
import com.meplus.inventory.service.BatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/central-batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService batchService;

    @PostMapping
    public ResponseEntity<BatchDto> addBatch(@RequestBody BatchDto dto) {
        return ResponseEntity.ok(batchService.addBatch(dto));
    }

    @GetMapping("/medicine/{medicineId}")
    public ResponseEntity<List<BatchDto>> getAllBatchesForMedicine(@PathVariable Long medicineId) {
        return ResponseEntity.ok(batchService.getAllBatchesForMedicine(medicineId));
    }

    @GetMapping("/expiring")
    public ResponseEntity<List<BatchDto>> getExpiringBatches(@RequestParam(defaultValue = "30") int warningDays) {
        return ResponseEntity.ok(batchService.getExpiringBatches(warningDays));
    }

    @GetMapping("/fefo/{medicineId}")
    public ResponseEntity<BatchDto> getNextFEFOBatch(@PathVariable Long medicineId) {
        return ResponseEntity.ok(batchService.getNextFEFOBatch(medicineId));
    }

    @PostMapping("/{batchId}/dispense")
    public ResponseEntity<Void> dispenseFromBatch(@PathVariable Long batchId, @RequestParam int quantity) {
        batchService.dispenseFromBatch(batchId, quantity);
        return ResponseEntity.ok().build();
    }
}
