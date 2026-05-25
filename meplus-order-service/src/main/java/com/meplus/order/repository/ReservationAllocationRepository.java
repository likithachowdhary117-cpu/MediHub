package com.meplus.order.repository;

import com.meplus.order.model.ReservationAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReservationAllocationRepository extends JpaRepository<ReservationAllocation, Long> {
    List<ReservationAllocation> findByReservationLineItemId(Long reservationLineItemId);
}
