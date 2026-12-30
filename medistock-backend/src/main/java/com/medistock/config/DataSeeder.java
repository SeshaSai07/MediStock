package com.medistock.config;

import com.medistock.entity.BatchStatus;
import com.medistock.entity.Category;
import com.medistock.entity.Medicine;
import com.medistock.entity.MedicineBatch;
import com.medistock.entity.Supplier;
import com.medistock.repository.CategoryRepository;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.SupplierRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository medicineBatchRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            log.info("DataSeeder skipped: database already contains categories.");
            return;
        }

        // 1. Categories (3)
        Category antibiotics = categoryRepository.save(Category.builder()
                .name("Antibiotics")
                .description("Bacterial infection medications")
                .build());
        Category painRelief = categoryRepository.save(Category.builder()
                .name("Pain Relief")
                .description("Analgesics, antipyretics, and anti-inflammatory medicines")
                .build());
        Category vitamins = categoryRepository.save(Category.builder()
                .name("Vitamins & Supplements")
                .description("Daily vitamins, minerals, and nutritional supplements")
                .build());

        // 2. Suppliers (2)
        supplierRepository.saveAll(List.of(
                Supplier.builder()
                        .name("MedCore Distributors")
                        .contactPerson("Ravi Kumar")
                        .phone("9876543210")
                        .email("sales@medcore.in")
                        .address("Plot 14, Pharma City, Hyderabad")
                        .build(),
                Supplier.builder()
                        .name("Apollo Pharma Supply")
                        .contactPerson("Sneha Reddy")
                        .phone("9123456780")
                        .email("orders@apollopharmasupply.in")
                        .address("22 Industrial Area, Bengaluru")
                        .build()
        ));

        LocalDate today = LocalDate.now();

        // 3. Medicines (5) — totalStock reflects ACTIVE batches only
        Medicine paracetamol = medicineRepository.save(Medicine.builder()
                .name("Paracetamol 500mg")
                .genericName("Acetaminophen")
                .manufacturer("Cipla")
                .category(painRelief)
                .unitPrice(new BigDecimal("25.00"))
                .reorderLevel(20)
                .totalStock(100)
                .build());

        Medicine amoxicillin = medicineRepository.save(Medicine.builder()
                .name("Amoxicillin 500mg")
                .genericName("Amoxicillin Trihydrate")
                .manufacturer("Sun Pharma")
                .category(antibiotics)
                .unitPrice(new BigDecimal("120.00"))
                .reorderLevel(25)
                .totalStock(95)
                .build());

        Medicine ibuprofen = medicineRepository.save(Medicine.builder()
                .name("Ibuprofen 400mg")
                .genericName("Ibuprofen")
                .manufacturer("Dr. Reddy's")
                .category(painRelief)
                .unitPrice(new BigDecimal("45.00"))
                .reorderLevel(20)
                .totalStock(0) // Expired batch excluded -> low stock
                .build());

        Medicine azithromycin = medicineRepository.save(Medicine.builder()
                .name("Azithromycin 250mg")
                .genericName("Azithromycin")
                .manufacturer("Cipla")
                .category(antibiotics)
                .unitPrice(new BigDecimal("95.00"))
                .reorderLevel(30)
                .totalStock(12) // Below reorder level -> low stock
                .build());

        Medicine vitaminD3 = medicineRepository.save(Medicine.builder()
                .name("Vitamin D3 60000 IU")
                .genericName("Cholecalciferol")
                .manufacturer("Abbott")
                .category(vitamins)
                .unitPrice(new BigDecimal("140.00"))
                .reorderLevel(15)
                .totalStock(60)
                .build());

        // 4. Batches (6): healthy (12+ mo), expiring soon (15 days), expired (past date)
        medicineBatchRepository.saveAll(List.of(
                MedicineBatch.builder()
                        .medicine(paracetamol)
                        .batchNumber("PCM-2026-01")
                        .quantityAvailable(100)
                        .manufacturingDate(today.minusMonths(2))
                        .expiryDate(today.plusMonths(18))
                        .purchasePrice(new BigDecimal("18.00"))
                        .sellingPrice(new BigDecimal("25.00"))
                        .status(BatchStatus.ACTIVE)
                        .build(),
                MedicineBatch.builder()
                        .medicine(amoxicillin)
                        .batchNumber("AMX-2026-01")
                        .quantityAvailable(80)
                        .manufacturingDate(today.minusMonths(1))
                        .expiryDate(today.plusMonths(14))
                        .purchasePrice(new BigDecimal("92.00"))
                        .sellingPrice(new BigDecimal("120.00"))
                        .status(BatchStatus.ACTIVE)
                        .build(),
                MedicineBatch.builder()
                        .medicine(amoxicillin)
                        .batchNumber("AMX-2026-02")
                        .quantityAvailable(15)
                        .manufacturingDate(today.minusMonths(11))
                        .expiryDate(today.plusDays(15)) // Expiring within 20 days
                        .purchasePrice(new BigDecimal("90.00"))
                        .sellingPrice(new BigDecimal("115.00"))
                        .status(BatchStatus.ACTIVE)
                        .build(),
                MedicineBatch.builder()
                        .medicine(ibuprofen)
                        .batchNumber("IBU-2025-01")
                        .quantityAvailable(30)
                        .manufacturingDate(today.minusMonths(18))
                        .expiryDate(today.minusDays(45)) // Already expired
                        .purchasePrice(new BigDecimal("30.00"))
                        .sellingPrice(new BigDecimal("45.00"))
                        .status(BatchStatus.EXPIRED)
                        .build(),
                MedicineBatch.builder()
                        .medicine(azithromycin)
                        .batchNumber("AZI-2026-01")
                        .quantityAvailable(12)
                        .manufacturingDate(today.minusMonths(3))
                        .expiryDate(today.plusMonths(12))
                        .purchasePrice(new BigDecimal("70.00"))
                        .sellingPrice(new BigDecimal("95.00"))
                        .status(BatchStatus.ACTIVE)
                        .build(),
                MedicineBatch.builder()
                        .medicine(vitaminD3)
                        .batchNumber("VTD-2026-01")
                        .quantityAvailable(60)
                        .manufacturingDate(today.minusMonths(1))
                        .expiryDate(today.plusMonths(16))
                        .purchasePrice(new BigDecimal("102.00"))
                        .sellingPrice(new BigDecimal("140.00"))
                        .status(BatchStatus.ACTIVE)
                        .build()
        ));

        log.info("DataSeeder completed: 3 categories, 2 suppliers, 5 medicines, 6 batches.");
    }
}
