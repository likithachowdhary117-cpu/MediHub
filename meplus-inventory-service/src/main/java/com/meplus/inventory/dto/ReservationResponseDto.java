package com.meplus.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationResponseDto {
    private Long medicineId;
    private String medicineName;
    private Long branchId;
    private Integer totalReserved;
    private List<StockAllocationDto> allocations;
    private String warning;
}
