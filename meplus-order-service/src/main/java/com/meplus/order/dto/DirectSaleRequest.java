package com.meplus.order.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DirectSaleRequest {
    private Long customerId;
    private Long branchId;
    private List<DirectSaleItemDto> items;
}
