package com.medistock.repository;

import com.medistock.entity.BatchStatus;
import com.medistock.entity.MedicineBatch;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicineBatchRepository extends JpaRepository<MedicineBatch, Long> {

    List<MedicineBatch> findByMedicineIdOrderByExpiryDateAsc(Long medicineId);

    List<MedicineBatch> findByMedicineIdAndStatusOrderByExpiryDateAsc(Long medicineId, BatchStatus status);

    List<MedicineBatch> findByExpiryDateBeforeAndStatus(LocalDate date, BatchStatus status);

    List<MedicineBatch> findByExpiryDateBetweenAndStatusOrderByExpiryDateAsc(
            LocalDate startDate, LocalDate endDate, BatchStatus status);

    boolean existsByBatchNumberIgnoreCase(String batchNumber);

    boolean existsByMedicineId(Long medicineId);

    List<MedicineBatch> findByStatusOrderByExpiryDateAsc(BatchStatus status);
}
