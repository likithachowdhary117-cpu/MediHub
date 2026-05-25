package com.meplus.order.controller;

import com.meplus.order.dto.ReservationRequest;
import com.meplus.order.model.Reservation;
import com.meplus.order.service.ReservationService;
import com.meplus.order.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final ReservationRepository reservationRepository;

    @PostMapping
    public ResponseEntity<Reservation> createReservation(@RequestBody ReservationRequest request) {
        return ResponseEntity.ok(reservationService.createReservation(request));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Reservation>> getCustomerReservations(@PathVariable Long customerId) {
        return ResponseEntity.ok(reservationRepository.findByCustomerId(customerId));
    }
}
