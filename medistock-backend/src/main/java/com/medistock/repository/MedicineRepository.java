package com.medistock.repository;

import com.medistock.entity.Medicine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    List<Medicine> findByNameContainingIgnoreCaseOrGenericNameContainingIgnoreCase(String name, String genericName);

    List<Medicine> findByCategoryId(Long categoryId);

    @Query("SELECT m FROM Medicine m WHERE m.totalStock <= m.reorderLevel ORDER BY m.totalStock ASC")
    List<Medicine> findLowStockMedicines();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
