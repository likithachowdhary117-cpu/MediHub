package com.meplus.order.service;

import com.meplus.order.dto.CheckoutRequest;
import com.meplus.order.dto.DirectSaleItemDto;
import com.meplus.order.dto.DirectSaleRequest;
import com.meplus.order.model.*;
import com.meplus.order.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceLineItemRepository lineItemRepository;
    private final InvoiceAllocationRepository allocationRepository;

    private final ReservationRepository reservationRepository;
    private final ReservationLineItemRepository reservationLineItemRepository;
    private final ReservationAllocationRepository reservationAllocationRepository;

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${services.inventory.url:http://localhost:8082}")
    private String inventoryServiceUrl;

    @Transactional
    public Invoice checkoutReservation(CheckoutRequest request) {
        log.info("Checking out reservation {}", request.getReservationNumber());
        
        Reservation reservation = reservationRepository.findByReservationNumber(request.getReservationNumber())
                .orElseThrow(() -> new RuntimeException("Reservation not found"));

        if (reservation.getStatus() != Reservation.ReservationStatus.PENDING_PAYMENT &&
                reservation.getStatus() != Reservation.ReservationStatus.CONFIRMED) {
            throw new RuntimeException("Reservation is not in check-outable status: " + reservation.getStatus());
        }

        if (reservation.getExpiryTime().isBefore(LocalDateTime.now())) {
            reservation.setStatus(Reservation.ReservationStatus.EXPIRED);
            reservationRepository.save(reservation);
            throw new RuntimeException("Reservation has expired and cannot be checked out.");
        }

        String invoiceNo = "INV" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNo)
                .customerId(reservation.getCustomerId())
                .branchId(reservation.getBranchId())
                .totalAmount(request.getTotalAmount())
                .status(Invoice.InvoiceStatus.PAID)
                .billingDate(LocalDateTime.now())
                .build();
        
        Invoice savedInvoice = invoiceRepository.save(invoice);

        // Confirm inventory deduction for allocations
        List<ReservationLineItem> lineItems = reservationLineItemRepository.findByReservationId(reservation.getId());
        for (ReservationLineItem item : lineItems) {
            List<ReservationAllocation> resAllocs = reservationAllocationRepository.findByReservationLineItemId(item.getId());

            // Build payload to confirm allocations
            List<Map<String, Object>> payload = new ArrayList<>();
            for (ReservationAllocation resAlloc : resAllocs) {
                Map<String, Object> allocMap = new HashMap<>();
                allocMap.put("batchNumber", resAlloc.getBatchNumber());
                allocMap.put("quantity", resAlloc.getQuantity());
                payload.add(allocMap);
            }

            String url = inventoryServiceUrl + "/api/inventory/confirm?branchId=" + reservation.getBranchId() +
                    "&medicineId=" + item.getMedicineId();
            try {
                restTemplate.postForEntity(url, payload, Void.class);
                log.info("Confirmed inventory allocation for item {}", item.getMedicineName());
            } catch (Exception ex) {
                log.error("Failed to confirm inventory deduction for item ID {}: {}", item.getMedicineId(), ex.getMessage());
                throw new RuntimeException("Failed to complete invoice checkout: " + ex.getMessage(), ex);
            }

            // Save invoice line items
            InvoiceLineItem invoiceLine = InvoiceLineItem.builder()
                    .invoiceId(savedInvoice.getId())
                    .medicineId(item.getMedicineId())
                    .medicineName(item.getMedicineName())
                    .quantity(item.getQuantity())
                    .price(request.getTotalAmount() / lineItems.size()) // Mock pricing distribution
                    .build();
            InvoiceLineItem savedInvoiceLine = lineItemRepository.save(invoiceLine);

            // Save invoice allocations for rollback records
            for (ReservationAllocation resAlloc : resAllocs) {
                InvoiceAllocation invoiceAlloc = InvoiceAllocation.builder()
                        .invoiceLineItemId(savedInvoiceLine.getId())
                        .batchNumber(resAlloc.getBatchNumber())
                        .quantity(resAlloc.getQuantity())
                        .build();
                allocationRepository.save(invoiceAlloc);
            }
        }

        reservation.setStatus(Reservation.ReservationStatus.COMPLETED);
        reservationRepository.save(reservation);

        return savedInvoice;
    }

    @Transactional
    public Invoice createDirectInvoice(DirectSaleRequest request) {
        log.info("Processing direct store checkout for customer {} at branch {}", request.getCustomerId(), request.getBranchId());

        String invoiceNo = "INV" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        double total = request.getItems().stream().mapToDouble(i -> i.getPrice() * i.getQuantity()).sum();

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNo)
                .customerId(request.getCustomerId())
                .branchId(request.getBranchId())
                .totalAmount(total)
                .status(Invoice.InvoiceStatus.PAID)
                .billingDate(LocalDateTime.now())
                .build();
        
        Invoice savedInvoice = invoiceRepository.save(invoice);

        for (DirectSaleItemDto item : request.getItems()) {
            // Call inventory service to perform direct sale under FEFO rules
            String url = inventoryServiceUrl + "/api/inventory/sale?branchId=" + request.getBranchId() +
                    "&medicineId=" + item.getMedicineId() + "&quantity=" + item.getQuantity();
            
            try {
                ResponseEntity<Map> response = restTemplate.postForEntity(url, null, Map.class);
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    Map<String, Object> body = response.getBody();
                    
                    InvoiceLineItem invoiceLine = InvoiceLineItem.builder()
                            .invoiceId(savedInvoice.getId())
                            .medicineId(item.getMedicineId())
                            .medicineName((String) body.get("medicineName"))
                            .quantity(item.getQuantity())
                            .price(item.getPrice())
                            .build();
                    InvoiceLineItem savedLine = lineItemRepository.save(invoiceLine);

                    // Track allocations
                    List<Map<String, Object>> allocs = (List<Map<String, Object>>) body.get("allocations");
                    for (Map<String, Object> alloc : allocs) {
                        InvoiceAllocation allocation = InvoiceAllocation.builder()
                                .invoiceLineItemId(savedLine.getId())
                                .batchNumber((String) alloc.get("batchNumber"))
                                .quantity((Integer) alloc.get("quantity"))
                                .build();
                        allocationRepository.save(allocation);
                    }
                } else {
                    throw new RuntimeException("Inventory service sale verification failed");
                }
            } catch (Exception ex) {
                log.error("Failed direct sale for medicine ID {}: {}", item.getMedicineId(), ex.getMessage());
                throw new RuntimeException("Sale failed: " + ex.getMessage(), ex);
            }
        }

        return savedInvoice;
    }

    @Transactional
    public Invoice cancelInvoice(String invoiceNumber, String reason) {
        log.warn("Cancelling invoice: {}, reason: {}", invoiceNumber, reason);

        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new RuntimeException("Invoice not found: " + invoiceNumber));

        if (invoice.getStatus() != Invoice.InvoiceStatus.PAID) {
            throw new RuntimeException("Only PAID invoices can be cancelled.");
        }

        invoice.setStatus(Invoice.InvoiceStatus.CANCELLED);
        invoice.setCancellationDate(LocalDateTime.now());
        invoice.setCancellationReason(reason);
        Invoice savedInvoice = invoiceRepository.save(invoice);

        // Refund stock to exact batches
        List<InvoiceLineItem> lineItems = lineItemRepository.findByInvoiceId(invoice.getId());
        for (InvoiceLineItem item : lineItems) {
            List<InvoiceAllocation> allocs = allocationRepository.findByInvoiceLineItemId(item.getId());

            List<Map<String, Object>> payload = new ArrayList<>();
            for (InvoiceAllocation alloc : allocs) {
                Map<String, Object> allocMap = new HashMap<>();
                allocMap.put("batchNumber", alloc.getBatchNumber());
                allocMap.put("quantity", alloc.getQuantity());
                payload.add(allocMap);
            }

            // Restore inventory in inventory service
            String url = inventoryServiceUrl + "/api/inventory/release?branchId=" + invoice.getBranchId() +
                    "&medicineId=" + item.getMedicineId();
            try {
                restTemplate.postForEntity(url, payload, Void.class);
                log.info("Restored stock for cancelled invoice line item: {}", item.getMedicineName());
            } catch (Exception ex) {
                log.error("Failed to restore stock for cancelled invoice item ID {}: {}", item.getMedicineId(), ex.getMessage());
                // For safety, log ledger reversal errors
            }
        }

        return savedInvoice;
    }
}
