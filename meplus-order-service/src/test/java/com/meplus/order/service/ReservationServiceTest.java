package com.meplus.order.service;

import com.meplus.order.model.Reservation;
import com.meplus.order.repository.ReservationAllocationRepository;
import com.meplus.order.repository.ReservationLineItemRepository;
import com.meplus.order.repository.ReservationRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationServiceTest {

    @Test
    void sweepExpiredReservationsMarksReservationExpired() {
        ReservationRepository reservationRepository = mock(ReservationRepository.class);
        ReservationLineItemRepository lineItemRepository = mock(ReservationLineItemRepository.class);
        ReservationAllocationRepository allocationRepository = mock(ReservationAllocationRepository.class);
        ReservationService service = new ReservationService(reservationRepository, lineItemRepository, allocationRepository);

        Reservation reservation = Reservation.builder()
                .id(1L)
                .reservationNumber("RES123")
                .customerId(10L)
                .branchId(2L)
                .reservationType(Reservation.ReservationType.ONLINE_CHECKOUT)
                .status(Reservation.ReservationStatus.PENDING_PAYMENT)
                .creationTime(LocalDateTime.now().minusHours(1))
                .expiryTime(LocalDateTime.now().minusMinutes(1))
                .build();

        when(reservationRepository.findByStatusInAndExpiryTimeBefore(any(), any())).thenReturn(List.of(reservation));
        when(lineItemRepository.findByReservationId(1L)).thenReturn(List.of());

        service.sweepExpiredReservations();

        assertThat(reservation.getStatus()).isEqualTo(Reservation.ReservationStatus.EXPIRED);
        verify(reservationRepository).save(reservation);
    }
}
