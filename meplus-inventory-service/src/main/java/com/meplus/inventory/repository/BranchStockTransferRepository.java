package com.meplus.inventory.repository;

import com.meplus.inventory.model.BranchStockTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BranchStockTransferRepository extends JpaRepository<BranchStockTransfer, Long> {
    List<BranchStockTransfer> findBySourceBranchId(Long sourceBranchId);
    List<BranchStockTransfer> findByTargetBranchId(Long targetBranchId);
}
