package com.meplus.inventory.repository;

import com.meplus.inventory.model.BatchInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface BatchInventoryRepository extends JpaRepository<BatchInventory, Long> {
    
    // Standard FEFO search
    List<BatchInventory> findByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
            Long branchId, Long medicineId, BatchInventory.BatchStatus status, Integer quantity);

    // Pessimistic locked FEFO search to prevent race conditions during checkout/reservation
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BatchInventory b WHERE b.branchId = :branchId AND b.medicineId = :medicineId AND b.status = :status AND b.quantity > :quantity ORDER BY b.expiryDate ASC")
    List<BatchInventory> findForUpdateByBranchIdAndMedicineIdAndStatusAndQuantityGreaterThanOrderByExpiryDateAsc(
            Long branchId, Long medicineId, BatchInventory.BatchStatus status, Integer quantity);

    Optional<BatchInventory> findByBranchIdAndMedicineIdAndBatchNumber(Long branchId, Long medicineId, String batchNumber);

    List<BatchInventory> findByBranchId(Long branchId);
}
