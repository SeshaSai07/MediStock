package com.medistock.service;

import com.medistock.dto.AlertSummaryResponse;
import com.medistock.dto.MedicineBatchResponse;
import com.medistock.dto.MedicineResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.scheduler.ExpiryAlertScheduler;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlertService {

    private static final int DEFAULT_EXPIRING_DAYS = 30;

    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository medicineBatchRepository;
    private final MedicineService medicineService;
    private final MedicineBatchService medicineBatchService;
    private final ExpiryAlertScheduler expiryAlertScheduler;

    public AlertSummaryResponse getSummary() {
        LocalDate today = LocalDate.now();
        long totalMedicines = medicineRepository.count();

        BigDecimal totalStockValue = medicineBatchRepository
                .findByStatusOrderByExpiryDateAsc(BatchStatus.ACTIVE)
                .stream()
                .filter(batch -> !batch.getExpiryDate().isBefore(today))
                .map(batch -> batch.getSellingPrice().multiply(BigDecimal.valueOf(batch.getQuantityAvailable())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        long lowStockCount = medicineService.findLowStock().size();
        long expiringSoonCount = medicineBatchService.findExpiring(DEFAULT_EXPIRING_DAYS).size();
        long expiredCount = medicineBatchService.findExpired().size();

        return AlertSummaryResponse.builder()
                .totalMedicines(totalMedicines)
                .totalStockValue(totalStockValue)
                .lowStockCount(lowStockCount)
                .expiringSoonCount(expiringSoonCount)
                .expiredCount(expiredCount)
                .build();
    }

    public List<MedicineResponse> getLowStock() {
        return medicineService.findLowStock();
    }

    public List<MedicineBatchResponse> getExpiring(int days) {
        return medicineBatchService.findExpiring(days);
    }

    public List<MedicineBatchResponse> getExpired() {
        return medicineBatchService.findExpired();
    }

    @Transactional
    public int runExpiryCheck() {
        return expiryAlertScheduler.markExpiredBatches();
    }
}
