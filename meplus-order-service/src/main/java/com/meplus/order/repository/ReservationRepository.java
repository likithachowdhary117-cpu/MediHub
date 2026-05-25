package com.meplus.order.repository;

import com.meplus.order.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    Optional<Reservation> findByReservationNumber(String reservationNumber);
    List<Reservation> findByStatusInAndExpiryTimeBefore(List<Reservation.ReservationStatus> statuses, LocalDateTime time);
    List<Reservation> findByCustomerId(Long customerId);
}
