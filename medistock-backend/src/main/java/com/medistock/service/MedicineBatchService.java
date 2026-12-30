package com.medistock.service;

import com.medistock.dto.MedicineBatchRequest;
import com.medistock.dto.MedicineBatchResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.entity.Medicine;
import com.medistock.entity.MedicineBatch;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MedicineBatchService {

    private final MedicineBatchRepository medicineBatchRepository;
    private final MedicineRepository medicineRepository;

    public List<MedicineBatchResponse> findByMedicineId(Long medicineId, BatchStatus status) {
        if (!medicineRepository.existsById(medicineId)) {
            throw new ResourceNotFoundException("Medicine", medicineId);
        }

        List<MedicineBatch> batches = (status == null)
                ? medicineBatchRepository.findByMedicineIdOrderByExpiryDateAsc(medicineId)
                : medicineBatchRepository.findByMedicineIdAndStatusOrderByExpiryDateAsc(medicineId, status);

        return batches.stream().map(this::toResponse).toList();
    }

    @Transactional
    public MedicineBatchResponse createBatch(Long medicineId, MedicineBatchRequest request) {
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new ResourceNotFoundException("Medicine", medicineId));

        String normalizedBatchNumber = request.getBatchNumber().trim();
        if (medicineBatchRepository.existsByBatchNumberIgnoreCase(normalizedBatchNumber)) {
            throw new DuplicateResourceException("Batch already exists with batch number: " + normalizedBatchNumber);
        }

        if (request.getManufacturingDate() != null
                && request.getManufacturingDate().isAfter(request.getExpiryDate())) {
            throw new IllegalArgumentException("Manufacturing date cannot be after expiry date");
        }

        LocalDate today = LocalDate.now();
        BatchStatus status;
        if (request.getExpiryDate().isBefore(today)) {
            status = BatchStatus.EXPIRED;
        } else if (request.getQuantityAvailable() == 0) {
            status = BatchStatus.DEPLETED;
        } else {
            status = BatchStatus.ACTIVE;
            medicine.setTotalStock(medicine.getTotalStock() + request.getQuantityAvailable());
            medicineRepository.save(medicine);
        }

        MedicineBatch batch = MedicineBatch.builder()
                .medicine(medicine)
                .batchNumber(normalizedBatchNumber)
                .quantityAvailable(request.getQuantityAvailable())
                .manufacturingDate(request.getManufacturingDate())
                .expiryDate(request.getExpiryDate())
                .purchasePrice(request.getPurchasePrice())
                .sellingPrice(request.getSellingPrice())
                .status(status)
                .build();

        return toResponse(medicineBatchRepository.save(batch));
    }

    public List<MedicineBatchResponse> findExpiring(int days) {
        if (days < 0) {
            throw new IllegalArgumentException("days parameter must be 0 or greater");
        }
        LocalDate today = LocalDate.now();
        LocalDate endDate = today.plusDays(days);
        return medicineBatchRepository
                .findByExpiryDateBetweenAndStatusOrderByExpiryDateAsc(today, endDate, BatchStatus.ACTIVE)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<MedicineBatchResponse> findExpired() {
        return medicineBatchRepository.findByStatusOrderByExpiryDateAsc(BatchStatus.EXPIRED).stream()
                .map(this::toResponse)
                .toList();
    }

    private MedicineBatchResponse toResponse(MedicineBatch batch) {
        long daysUntilExpiry = ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiryDate());
        return MedicineBatchResponse.builder()
                .id(batch.getId())
                .medicineId(batch.getMedicine().getId())
                .medicineName(batch.getMedicine().getName())
                .batchNumber(batch.getBatchNumber())
                .quantityAvailable(batch.getQuantityAvailable())
                .manufacturingDate(batch.getManufacturingDate())
                .expiryDate(batch.getExpiryDate())
                .purchasePrice(batch.getPurchasePrice())
                .sellingPrice(batch.getSellingPrice())
                .status(batch.getStatus())
                .daysUntilExpiry(daysUntilExpiry)
                .createdAt(batch.getCreatedAt())
                .updatedAt(batch.getUpdatedAt())
                .build();
    }
}
