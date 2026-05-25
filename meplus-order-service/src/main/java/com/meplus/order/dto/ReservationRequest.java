package com.meplus.order.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservationRequest {
    private Long customerId;
    private Long branchId;
    private List<ReservationRequestItem> items;
    private String reservationType; // "ONLINE_CHECKOUT" or "PICKUP_OR_DELIVERY"
}
