package com.meplus.inventory.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LowStockEvent implements Serializable {
    private Long medicineId;
    private String medicineName;
    private Long branchId;
    private Integer currentStock;
    private Integer threshold;
    private Integer suggestedReorderQuantity;
}
