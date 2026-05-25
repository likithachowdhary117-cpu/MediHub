package com.meplus.order.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_number", unique = true, nullable = false)
    private String reservationNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ReservationStatus status = ReservationStatus.PENDING_PAYMENT;

    @Column(name = "creation_time", nullable = false)
    private LocalDateTime creationTime;

    @Column(name = "expiry_time", nullable = false)
    private LocalDateTime expiryTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_type", nullable = false)
    private ReservationType reservationType; // ONLINE_CHECKOUT (30 min) or PICKUP_OR_DELIVERY (12 hrs)

    public enum ReservationStatus {
        PENDING_PAYMENT, // Short term 30 minutes
        CONFIRMED,       // 12 hours hold active
        COMPLETED,       // Sold/Invoiced
        EXPIRED,         // Timed out
        CANCELLED        // Cancelled by user
    }

    public enum ReservationType {
        ONLINE_CHECKOUT,
        PICKUP_OR_DELIVERY
    }
}
