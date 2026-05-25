package com.meplus.order.repository;

import com.meplus.order.model.ReservationLineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReservationLineItemRepository extends JpaRepository<ReservationLineItem, Long> {
    List<ReservationLineItem> findByReservationId(Long reservationId);
}
