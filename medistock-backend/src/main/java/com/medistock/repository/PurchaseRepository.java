package com.medistock.repository;

import com.medistock.entity.Purchase;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    List<Purchase> findAllByOrderByPurchaseDateDescIdDesc();

    List<Purchase> findBySupplierIdOrderByPurchaseDateDescIdDesc(Long supplierId);

    boolean existsByInvoiceNumberIgnoreCase(String invoiceNumber);
}
