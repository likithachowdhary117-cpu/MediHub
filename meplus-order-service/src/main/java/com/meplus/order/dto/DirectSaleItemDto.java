package com.meplus.order.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DirectSaleItemDto {
    private Long medicineId;
    private Integer quantity;
    private Double price;
}
