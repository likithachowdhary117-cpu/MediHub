package com.meplus.inventory.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "branch_stock_transfers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BranchStockTransfer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_branch_id", nullable = false)
    private Long sourceBranchId;

    @Column(name = "target_branch_id", nullable = false)
    private Long targetBranchId;

    @Column(name = "medicine_id", nullable = false)
    private Long medicineId;

    @Column(name = "batch_number", nullable = false)
    private String batchNumber;

    @Column(nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private TransferStatus status = TransferStatus.IN_TRANSIT;

    @Column(name = "transfer_date")
    private LocalDate transferDate;

    @Column(name = "receipt_date")
    private LocalDate receiptDate;

    public enum TransferStatus {
        IN_TRANSIT,
        RECEIVED,
        CANCELLED
    }
}
