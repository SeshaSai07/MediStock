package com.medistock.scheduler;

import com.medistock.entity.BatchStatus;
import com.medistock.entity.Medicine;
import com.medistock.entity.MedicineBatch;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiryAlertScheduler {

    private final MedicineBatchRepository medicineBatchRepository;
    private final MedicineRepository medicineRepository;

    @Scheduled(cron = "0 0 0 * * ?")
    @Transactional
    public int markExpiredBatches() {
        List<MedicineBatch> expired = medicineBatchRepository
                .findByExpiryDateBeforeAndStatus(LocalDate.now(), BatchStatus.ACTIVE);

        for (MedicineBatch batch : expired) {
            batch.setStatus(BatchStatus.EXPIRED);
            medicineBatchRepository.save(batch);

            Medicine medicine = batch.getMedicine();
            int updatedStock = Math.max(0, medicine.getTotalStock() - batch.getQuantityAvailable());
            medicine.setTotalStock(updatedStock);
            medicineRepository.save(medicine);
        }

        if (!expired.isEmpty()) {
            log.info("ExpiryAlertScheduler marked {} batch(es) as EXPIRED and updated medicine totalStock.", expired.size());
        } else {
            log.debug("ExpiryAlertScheduler found no newly expired ACTIVE batches.");
        }

        return expired.size();
    }
}
