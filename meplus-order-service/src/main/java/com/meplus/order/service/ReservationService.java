package com.meplus.order.service;

import com.meplus.order.dto.ReservationRequest;
import com.meplus.order.dto.ReservationRequestItem;
import com.meplus.order.model.Reservation;
import com.meplus.order.model.ReservationAllocation;
import com.meplus.order.model.ReservationLineItem;
import com.meplus.order.repository.ReservationAllocationRepository;
import com.meplus.order.repository.ReservationLineItemRepository;
import com.meplus.order.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ReservationLineItemRepository lineItemRepository;
    private final ReservationAllocationRepository allocationRepository;
    
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${services.inventory.url:http://localhost:8082}")
    private String inventoryServiceUrl;

    @Transactional
    public Reservation createReservation(ReservationRequest request) {
        log.info("Creating reservation of type {} for customer {} at branch {}", request.getReservationType(), request.getCustomerId(), request.getBranchId());

        String resNumber = "RES" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Reservation.ReservationType resType = Reservation.ReservationType.valueOf(request.getReservationType().toUpperCase());
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiryTime = resType == Reservation.ReservationType.ONLINE_CHECKOUT 
                ? now.plusMinutes(30) 
                : now.plusHours(12);

        // Define status based on type
        Reservation.ReservationStatus status = resType == Reservation.ReservationType.ONLINE_CHECKOUT
                ? Reservation.ReservationStatus.PENDING_PAYMENT
                : Reservation.ReservationStatus.CONFIRMED;

        Reservation reservation = Reservation.builder()
                .reservationNumber(resNumber)
                .customerId(request.getCustomerId())
                .branchId(request.getBranchId())
                .reservationType(resType)
                .status(status)
                .creationTime(now)
                .expiryTime(expiryTime)
                .build();

        Reservation savedReservation = reservationRepository.save(reservation);

        // Reserve stock in inventory service for each item
        for (ReservationRequestItem item : request.getItems()) {
            try {
                String url = inventoryServiceUrl + "/api/inventory/reserve?branchId=" + request.getBranchId() +
                        "&medicineId=" + item.getMedicineId() + "&quantity=" + item.getQuantity();
                log.info("Calling inventory service: {}", url);
                
                ResponseEntity<Map> response = restTemplate.postForEntity(url, null, Map.class);
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    Map<String, Object> body = response.getBody();
                    
                    ReservationLineItem lineItem = ReservationLineItem.builder()
                            .reservationId(savedReservation.getId())
                            .medicineId(item.getMedicineId())
                            .medicineName((String) body.get("medicineName"))
                            .quantity(item.getQuantity())
                            .build();
                    ReservationLineItem savedLineItem = lineItemRepository.save(lineItem);

                    // Track allocations
                    List<Map<String, Object>> allocs = (List<Map<String, Object>>) body.get("allocations");
                    for (Map<String, Object> alloc : allocs) {
                        ReservationAllocation allocation = ReservationAllocation.builder()
                                .reservationLineItemId(savedLineItem.getId())
                                .batchNumber((String) alloc.get("batchNumber"))
                                .quantity((Integer) alloc.get("quantity"))
                                .build();
                        allocationRepository.save(allocation);
                    }
                } else {
                    throw new RuntimeException("Inventory service reservation failed");
                }
            } catch (Exception ex) {
                log.error("Failed to reserve item ID {}: {}", item.getMedicineId(), ex.getMessage());
                // In a production app, we would perform compensation logic (release already reserved items)
                throw new RuntimeException("Reservation failed due to stock allocation error: " + ex.getMessage(), ex);
            }
        }

        return savedReservation;
    }

    // Runs every 30 seconds to clean up expired bookings
    @Scheduled(fixedRate = 30000)
    @Transactional
    public void sweepExpiredReservations() {
        log.info("Checking for expired reservations...");
        List<Reservation> expiredList = reservationRepository.findByStatusInAndExpiryTimeBefore(
                List.of(Reservation.ReservationStatus.PENDING_PAYMENT, Reservation.ReservationStatus.CONFIRMED),
                LocalDateTime.now()
        );

        for (Reservation res : expiredList) {
            log.warn("Reservation {} has EXPIRED. Commencing inventory rollback...", res.getReservationNumber());
            res.setStatus(Reservation.ReservationStatus.EXPIRED);
            reservationRepository.save(res);

            // Release stock back to exact batches
            List<ReservationLineItem> lineItems = lineItemRepository.findByReservationId(res.getId());
            for (ReservationLineItem item : lineItems) {
                List<ReservationAllocation> allocs = allocationRepository.findByReservationLineItemId(item.getId());
                
                // Map allocations to send to inventory service
                List<Map<String, Object>> payload = new ArrayList<>();
                for (ReservationAllocation alloc : allocs) {
                    Map<String, Object> allocMap = new HashMap<>();
                    allocMap.put("batchNumber", alloc.getBatchNumber());
                    allocMap.put("quantity", alloc.getQuantity());
                    payload.add(allocMap);
                }

                String url = inventoryServiceUrl + "/api/inventory/release?branchId=" + res.getBranchId() +
                        "&medicineId=" + item.getMedicineId();
                try {
                    restTemplate.postForEntity(url, payload, Void.class);
                    log.info("Released stock for item {} back to branch {}", item.getMedicineName(), res.getBranchId());
                } catch (Exception ex) {
                    log.error("Failed to release stock for reservation item: {}", ex.getMessage());
                }
            }
        }
    }
}
