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
public class BatchDepletedEvent implements Serializable {
    private Long branchId;
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
}
