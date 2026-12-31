package com.medistock.service;

import com.medistock.dto.PurchaseItemRequest;
import com.medistock.dto.PurchaseItemResponse;
import com.medistock.dto.PurchaseRequest;
import com.medistock.dto.PurchaseResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.entity.Medicine;
import com.medistock.entity.MedicineBatch;
import com.medistock.entity.Purchase;
import com.medistock.entity.PurchaseItem;
import com.medistock.entity.Supplier;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.PurchaseRepository;
import com.medistock.repository.SupplierRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final SupplierRepository supplierRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository medicineBatchRepository;

    public List<PurchaseResponse> findAll(Long supplierId) {
        List<Purchase> purchases = (supplierId == null)
                ? purchaseRepository.findAllByOrderByPurchaseDateDescIdDesc()
                : purchaseRepository.findBySupplierIdOrderByPurchaseDateDescIdDesc(supplierId);
        return purchases.stream().map(this::toResponse).toList();
    }

    public PurchaseResponse findById(Long id) {
        Purchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase", id));
        return toResponse(purchase);
    }

    @Transactional
    public PurchaseResponse createPurchase(PurchaseRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", request.getSupplierId()));

        String normalizedInvoice = request.getInvoiceNumber().trim();
        if (purchaseRepository.existsByInvoiceNumberIgnoreCase(normalizedInvoice)) {
            throw new DuplicateResourceException("Purchase already exists with invoice number: " + normalizedInvoice);
        }

        LocalDate today = LocalDate.now();
        Set<String> seenBatchNumbers = new HashSet<>();

        Purchase purchase = Purchase.builder()
                .invoiceNumber(normalizedInvoice)
                .supplier(supplier)
                .purchaseDate(request.getPurchaseDate())
                .notes(normalizeOptional(request.getNotes()))
                .totalAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (PurchaseItemRequest itemReq : request.getItems()) {
            Medicine medicine = medicineRepository.findById(itemReq.getMedicineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Medicine", itemReq.getMedicineId()));

            String batchNumber = itemReq.getBatchNumber().trim();
            if (!seenBatchNumbers.add(batchNumber.toLowerCase())
                    || medicineBatchRepository.existsByBatchNumberIgnoreCase(batchNumber)) {
                throw new DuplicateResourceException("Batch already exists with batch number: " + batchNumber);
            }

            if (itemReq.getExpiryDate().isBefore(today)) {
                throw new IllegalArgumentException(
                        "Cannot purchase already expired batch '" + batchNumber + "' (expiryDate: " + itemReq.getExpiryDate() + ")");
            }

            if (itemReq.getManufacturingDate() != null
                    && itemReq.getManufacturingDate().isAfter(itemReq.getExpiryDate())) {
                throw new IllegalArgumentException(
                        "Manufacturing date cannot be after expiry date for batch '" + batchNumber + "'");
            }

            MedicineBatch batch = medicineBatchRepository.save(MedicineBatch.builder()
                    .medicine(medicine)
                    .batchNumber(batchNumber)
                    .quantityAvailable(itemReq.getQuantity())
                    .manufacturingDate(itemReq.getManufacturingDate())
                    .expiryDate(itemReq.getExpiryDate())
                    .purchasePrice(itemReq.getUnitPurchasePrice().setScale(2, RoundingMode.HALF_UP))
                    .sellingPrice(itemReq.getSellingPrice().setScale(2, RoundingMode.HALF_UP))
                    .status(BatchStatus.ACTIVE)
                    .build());

            medicine.setTotalStock(medicine.getTotalStock() + itemReq.getQuantity());
            medicineRepository.save(medicine);

            BigDecimal subtotal = itemReq.getUnitPurchasePrice()
                    .multiply(BigDecimal.valueOf(itemReq.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            PurchaseItem purchaseItem = PurchaseItem.builder()
                    .medicine(medicine)
                    .batch(batch)
                    .batchNumber(batch.getBatchNumber())
                    .quantity(itemReq.getQuantity())
                    .unitPurchasePrice(itemReq.getUnitPurchasePrice().setScale(2, RoundingMode.HALF_UP))
                    .sellingPrice(itemReq.getSellingPrice().setScale(2, RoundingMode.HALF_UP))
                    .expiryDate(itemReq.getExpiryDate())
                    .subtotal(subtotal)
                    .build();

            purchase.addItem(purchaseItem);
            totalAmount = totalAmount.add(subtotal);
        }

        purchase.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        return toResponse(purchaseRepository.save(purchase));
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private PurchaseResponse toResponse(Purchase purchase) {
        List<PurchaseItemResponse> itemResponses = purchase.getItems().stream()
                .map(item -> PurchaseItemResponse.builder()
                        .id(item.getId())
                        .medicineId(item.getMedicine().getId())
                        .medicineName(item.getMedicine().getName())
                        .batchId(item.getBatch().getId())
                        .batchNumber(item.getBatchNumber())
                        .quantity(item.getQuantity())
                        .unitPurchasePrice(item.getUnitPurchasePrice())
                        .sellingPrice(item.getSellingPrice())
                        .expiryDate(item.getExpiryDate())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return PurchaseResponse.builder()
                .id(purchase.getId())
                .invoiceNumber(purchase.getInvoiceNumber())
                .supplierId(purchase.getSupplier().getId())
                .supplierName(purchase.getSupplier().getName())
                .purchaseDate(purchase.getPurchaseDate())
                .totalAmount(purchase.getTotalAmount())
                .notes(purchase.getNotes())
                .createdAt(purchase.getCreatedAt())
                .items(itemResponses)
                .build();
    }
}
