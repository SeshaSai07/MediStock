package com.medistock.service;

import com.medistock.dto.SaleItemRequest;
import com.medistock.dto.SaleItemResponse;
import com.medistock.dto.SaleRequest;
import com.medistock.dto.SaleResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.entity.Medicine;
import com.medistock.entity.MedicineBatch;
import com.medistock.entity.Sale;
import com.medistock.entity.SaleItem;
import com.medistock.exception.InsufficientStockException;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.SaleRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SaleService {

    private static final String RECEIPT_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final DateTimeFormatter RECEIPT_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SaleRepository saleRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository medicineBatchRepository;

    public List<SaleResponse> findAll() {
        return saleRepository.findAllByOrderBySaleDateDescIdDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public SaleResponse findById(Long id) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale", id));
        return toResponse(sale);
    }

    @Transactional
    public SaleResponse createSale(SaleRequest request) {
        LocalDate today = LocalDate.now();

        Sale sale = Sale.builder()
                .receiptNumber(generateReceiptNumber(today))
                .customerName(normalizeOptional(request.getCustomerName()))
                .customerPhone(normalizeOptional(request.getCustomerPhone()))
                .saleDate(LocalDateTime.now())
                .paymentMethod(request.getPaymentMethod())
                .totalAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (SaleItemRequest itemReq : request.getItems()) {
            Medicine medicine = medicineRepository.findById(itemReq.getMedicineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Medicine", itemReq.getMedicineId()));

            // Strict FEFO: earliest expiry ACTIVE batches that are not expired today
            List<MedicineBatch> sellableBatches = medicineBatchRepository
                    .findByMedicineIdAndStatusOrderByExpiryDateAsc(medicine.getId(), BatchStatus.ACTIVE)
                    .stream()
                    .filter(batch -> !batch.getExpiryDate().isBefore(today) && batch.getQuantityAvailable() > 0)
                    .toList();

            int totalAvailable = sellableBatches.stream()
                    .mapToInt(MedicineBatch::getQuantityAvailable)
                    .sum();

            if (totalAvailable < itemReq.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient sellable stock for '" + medicine.getName()
                                + "': requested " + itemReq.getQuantity()
                                + ", available " + totalAvailable);
            }

            int remaining = itemReq.getQuantity();
            for (MedicineBatch batch : sellableBatches) {
                if (remaining == 0) {
                    break;
                }

                int deduct = Math.min(batch.getQuantityAvailable(), remaining);
                int newBatchQty = batch.getQuantityAvailable() - deduct;
                batch.setQuantityAvailable(newBatchQty);
                if (newBatchQty == 0) {
                    batch.setStatus(BatchStatus.DEPLETED);
                }
                medicineBatchRepository.save(batch);

                BigDecimal unitSellingPrice = batch.getSellingPrice().setScale(2, RoundingMode.HALF_UP);
                BigDecimal subtotal = unitSellingPrice
                        .multiply(BigDecimal.valueOf(deduct))
                        .setScale(2, RoundingMode.HALF_UP);

                SaleItem saleItem = SaleItem.builder()
                        .medicine(medicine)
                        .batch(batch)
                        .quantity(deduct)
                        .unitSellingPrice(unitSellingPrice)
                        .subtotal(subtotal)
                        .build();

                sale.addItem(saleItem);
                totalAmount = totalAmount.add(subtotal);
                remaining -= deduct;
            }

            medicine.setTotalStock(Math.max(0, medicine.getTotalStock() - itemReq.getQuantity()));
            medicineRepository.save(medicine);
        }

        sale.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        return toResponse(saleRepository.save(sale));
    }

    private String generateReceiptNumber(LocalDate date) {
        String datePart = date.format(RECEIPT_DATE_FORMAT);
        String candidate;
        do {
            StringBuilder suffix = new StringBuilder(4);
            for (int i = 0; i < 4; i++) {
                suffix.append(RECEIPT_CHARS.charAt(RANDOM.nextInt(RECEIPT_CHARS.length())));
            }
            candidate = "RCP-" + datePart + "-" + suffix;
        } while (saleRepository.existsByReceiptNumberIgnoreCase(candidate));
        return candidate;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SaleResponse toResponse(Sale sale) {
        List<SaleItemResponse> itemResponses = sale.getItems().stream()
                .map(item -> SaleItemResponse.builder()
                        .id(item.getId())
                        .medicineId(item.getMedicine().getId())
                        .medicineName(item.getMedicine().getName())
                        .batchId(item.getBatch().getId())
                        .batchNumber(item.getBatch().getBatchNumber())
                        .quantity(item.getQuantity())
                        .unitSellingPrice(item.getUnitSellingPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return SaleResponse.builder()
                .id(sale.getId())
                .receiptNumber(sale.getReceiptNumber())
                .customerName(sale.getCustomerName())
                .customerPhone(sale.getCustomerPhone())
                .saleDate(sale.getSaleDate())
                .totalAmount(sale.getTotalAmount())
                .paymentMethod(sale.getPaymentMethod())
                .items(itemResponses)
                .build();
    }
}
