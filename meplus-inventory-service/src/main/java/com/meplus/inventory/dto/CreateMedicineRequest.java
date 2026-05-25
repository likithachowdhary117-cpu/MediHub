package com.meplus.inventory.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateMedicineRequest {
    @NotBlank
    private String name;
    private String description;
    private String genericName;
    private String manufacturer;
    private String category;
    @NotNull
    private BigDecimal price;
    @Min(0)
    private int reorderThreshold = 10;
    @Min(0)
    private int lowStockThreshold = 10;
    private boolean prescriptionRequired = false;
    private boolean active = true;
    private Long supplierId; // optional, can be null
}
