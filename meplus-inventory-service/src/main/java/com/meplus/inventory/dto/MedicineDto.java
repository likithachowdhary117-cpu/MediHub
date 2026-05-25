package com.meplus.inventory.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class MedicineDto {
    private Long id;
    @NotBlank private String name;
    private String genericName;
    private String manufacturer;
    private String category;
    private String description;
    @NotNull private BigDecimal price;
    private int lowStockThreshold;
    private boolean prescriptionRequired;
    private boolean active;
    private Long supplierId;
    private String supplierName;
}
