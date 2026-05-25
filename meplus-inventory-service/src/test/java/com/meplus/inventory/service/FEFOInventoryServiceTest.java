package com.meplus.inventory.service;

import com.meplus.inventory.dto.ReservationResponseDto;
import com.meplus.inventory.model.BatchInventory;
import com.meplus.inventory.model.Medicine;
import com.meplus.inventory.repository.BatchInventoryRepository;
import com.meplus.inventory.repository.MedicineRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FEFOInventoryServiceTest {

    @Test
    void reserveStockAllocatesOldestBatchFirst() {
        BatchInventoryRepository batchRepository = mock(BatchInventoryRepository.class);
        MedicineRepository medicineRepository = mock(MedicineRepository.class);
        AlertPublisher alertPublisher = mock(AlertPublisher.class);
        FEFOInventoryService service = new FEFOInventoryService(batchRepository, medicineRepository, alertPublisher);

        Medicine medicine = Medicine.builder()
                .id(7L)
                .name("Paracetamol")
                .reorderThreshold(1)
                .build();
        BatchInventory older = batch("B-1", 5, LocalDate.now().plusDays(45));
        BatchInventory newer = batch("B-2", 10, LocalDate.now().plusDays(90));

        when(medicineRepository.findById(7L)).thenReturn(Optional.of(medicine));
        when(batchRepository.findForUpdateByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
                3L, 7L, BatchInventory.BatchStatus.ACTIVE, 0)).thenReturn(List.of(older, newer));
        when(batchRepository.findByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
                3L, 7L, BatchInventory.BatchStatus.ACTIVE, 0)).thenReturn(List.of(older, newer));

        ReservationResponseDto response = service.reserveStock(3L, 7L, 8);

        assertThat(response.getTotalReserved()).isEqualTo(8);
        assertThat(response.getAllocations()).extracting("batchNumber").containsExactly("B-1", "B-2");
        assertThat(older.getQuantity()).isZero();
        assertThat(older.getReservedQuantity()).isEqualTo(5);
        assertThat(newer.getQuantity()).isEqualTo(7);
        assertThat(newer.getReservedQuantity()).isEqualTo(3);
        verify(batchRepository).save(any(BatchInventory.class));
    }

    private static BatchInventory batch(String batchNumber, int quantity, LocalDate expiryDate) {
        return BatchInventory.builder()
                .branchId(3L)
                .medicineId(7L)
                .batchNumber(batchNumber)
                .quantity(quantity)
                .reservedQuantity(0)
                .expiryDate(expiryDate)
                .status(BatchInventory.BatchStatus.ACTIVE)
                .build();
    }
}
