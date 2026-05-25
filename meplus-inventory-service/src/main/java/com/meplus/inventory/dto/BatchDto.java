package com.meplus.inventory.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class BatchDto {
    private Long id;
    private String batchNumber;
    private Long medicineId;
    private String medicineName;
    private LocalDate manufacturingDate;
    private LocalDate expiryDate;
    private int quantity;
    private int remainingQuantity;
    private BigDecimal purchasePrice;
    private BigDecimal sellingPrice;
    private String status;
    private Long supplierId;
    private String supplierName;
    private LocalDate receivedDate;
    private long daysUntilExpiry;
}
