package com.meplus.inventory.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "batch_inventories")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchInventory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_number", nullable = false)
    private String batchNumber;

    @Column(nullable = false)
    private Integer quantity; // Available stock for purchase/new reservations

    @Column(name = "reserved_quantity", nullable = false)
    @Builder.Default
    private Integer reservedQuantity = 0; // Stock currently held in active reservations

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    private String supplier;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "medicine_id", nullable = false)
    private Long medicineId;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BatchStatus status = BatchStatus.ACTIVE;

    public enum BatchStatus {
        ACTIVE,
        EXPIRED
    }
}
