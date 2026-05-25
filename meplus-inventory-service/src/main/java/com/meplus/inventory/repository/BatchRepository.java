package com.meplus.inventory.repository;

import com.meplus.inventory.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    // FEFO: First Expiry First Out - order by expiryDate ascending
    @Query("SELECT b FROM Batch b WHERE b.medicine.id = :medicineId AND b.status = com.meplus.inventory.model.BatchStatus.ACTIVE AND b.remainingQuantity > 0 ORDER BY b.expiryDate ASC")
    List<Batch> findActiveBatchesByMedicineFEFO(Long medicineId);

    List<Batch> findByStatus(BatchStatus status);

    @Query("SELECT b FROM Batch b WHERE b.expiryDate <= :warningDate AND b.status = com.meplus.inventory.model.BatchStatus.ACTIVE")
    List<Batch> findBatchesExpiringBefore(LocalDate warningDate);

    @Query("SELECT b FROM Batch b WHERE b.expiryDate < :today AND b.status <> com.meplus.inventory.model.BatchStatus.EXPIRED AND b.status <> com.meplus.inventory.model.BatchStatus.DEPLETED")
    List<Batch> findExpiredBatches(LocalDate today);

    List<Batch> findByMedicineId(Long medicineId);
}
