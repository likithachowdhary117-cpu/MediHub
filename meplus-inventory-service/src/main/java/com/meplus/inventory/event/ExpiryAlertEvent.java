package com.meplus.inventory.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpiryAlertEvent implements Serializable {
    private Long branchId;
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private LocalDate expiryDate;
    private Long daysRemaining;
    private String alertType; // e.g. "NEAR_EXPIRY", "EXPIRED"
}
