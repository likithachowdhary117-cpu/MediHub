package com.meplus.order.repository;

import com.meplus.order.model.InvoiceAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvoiceAllocationRepository extends JpaRepository<InvoiceAllocation, Long> {
    List<InvoiceAllocation> findByInvoiceLineItemId(Long invoiceLineItemId);
}
