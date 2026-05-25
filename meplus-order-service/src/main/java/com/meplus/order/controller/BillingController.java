package com.meplus.order.controller;

import com.meplus.order.dto.CheckoutRequest;
import com.meplus.order.dto.DirectSaleRequest;
import com.meplus.order.model.Invoice;
import com.meplus.order.service.BillingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @PostMapping("/checkout")
    public ResponseEntity<Invoice> checkout(@RequestBody CheckoutRequest request) {
        return ResponseEntity.ok(billingService.checkoutReservation(request));
    }

    @PostMapping("/sale")
    public ResponseEntity<Invoice> createDirectSale(@RequestBody DirectSaleRequest request) {
        return ResponseEntity.ok(billingService.createDirectInvoice(request));
    }

    @PostMapping("/invoices/{invoiceNumber}/cancel")
    public ResponseEntity<Invoice> cancelInvoice(@PathVariable String invoiceNumber, 
                                                 @RequestParam String reason) {
        return ResponseEntity.ok(billingService.cancelInvoice(invoiceNumber, reason));
    }
}
