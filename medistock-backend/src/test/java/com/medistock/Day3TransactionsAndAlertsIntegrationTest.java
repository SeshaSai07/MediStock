package com.medistock;

import static org.assertj.core.api.Assertions.assertThat;

import com.medistock.dto.AlertSummaryResponse;
import com.medistock.dto.MedicineBatchResponse;
import com.medistock.dto.MedicineResponse;
import com.medistock.dto.PurchaseItemRequest;
import com.medistock.dto.PurchaseRequest;
import com.medistock.dto.PurchaseResponse;
import com.medistock.dto.SaleItemRequest;
import com.medistock.dto.SaleRequest;
import com.medistock.dto.SaleResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.entity.Category;
import com.medistock.entity.Medicine;
import com.medistock.entity.MedicineBatch;
import com.medistock.entity.PaymentMethod;
import com.medistock.entity.Supplier;
import com.medistock.repository.CategoryRepository;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.PurchaseRepository;
import com.medistock.repository.SaleRepository;
import com.medistock.repository.SupplierRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class Day3TransactionsAndAlertsIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Autowired
    private MedicineBatchRepository medicineBatchRepository;

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    private Supplier supplier1;
    private Supplier supplier2;
    private Medicine paracetamol;
    private Medicine amoxicillin;

    @BeforeEach
    void setUp() {
        saleRepository.deleteAll();
        purchaseRepository.deleteAll();
        medicineBatchRepository.deleteAll();
        medicineRepository.deleteAll();
        categoryRepository.deleteAll();
        supplierRepository.deleteAll();

        Category cat = categoryRepository.save(Category.builder().name("Pain Relief").build());
        supplier1 = supplierRepository.save(Supplier.builder().name("MedCore Distributors").phone("9876543210").build());
        supplier2 = supplierRepository.save(Supplier.builder().name("Apollo Pharma Supply").phone("9123456780").build());

        paracetamol = medicineRepository.save(Medicine.builder()
                .name("Paracetamol 500mg")
                .genericName("Acetaminophen")
                .manufacturer("Cipla")
                .category(cat)
                .unitPrice(new BigDecimal("25.00"))
                .reorderLevel(20)
                .totalStock(0)
                .build());

        amoxicillin = medicineRepository.save(Medicine.builder()
                .name("Amoxicillin 500mg")
                .genericName("Amoxicillin")
                .manufacturer("Sun Pharma")
                .category(cat)
                .unitPrice(new BigDecimal("100.00"))
                .reorderLevel(10)
                .totalStock(0)
                .build());
    }

    @Test
    @SuppressWarnings("unchecked")
    void purchaseFlowCreatesBatchesSyncsStockAndEnforcesConstraints() {
        LocalDate today = LocalDate.now();

        PurchaseRequest req = PurchaseRequest.builder()
                .supplierId(supplier1.getId())
                .invoiceNumber("INV-101")
                .purchaseDate(today)
                .notes("Initial restock")
                .items(List.of(
                        PurchaseItemRequest.builder()
                                .medicineId(paracetamol.getId())
                                .batchNumber("B-201")
                                .quantity(50)
                                .unitPurchasePrice(new BigDecimal("15.00"))
                                .sellingPrice(new BigDecimal("22.00"))
                                .expiryDate(today.plusMonths(12))
                                .build(),
                        PurchaseItemRequest.builder()
                                .medicineId(amoxicillin.getId())
                                .batchNumber("B-202")
                                .quantity(20)
                                .unitPurchasePrice(new BigDecimal("70.00"))
                                .sellingPrice(new BigDecimal("100.00"))
                                .expiryDate(today.plusDays(15))
                                .build()
                ))
                .build();

        ResponseEntity<PurchaseResponse> created = restTemplate.postForEntity("/api/purchases", req, PurchaseResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull();
        // Server-side total: (50 * 15.00) + (20 * 70.00) = 750.00 + 1400.00 = 2150.00
        assertThat(created.getBody().getTotalAmount()).isEqualByComparingTo("2150.00");
        assertThat(created.getBody().getItems()).hasSize(2);
        assertThat(medicineRepository.findById(paracetamol.getId()).orElseThrow().getTotalStock()).isEqualTo(50);
        assertThat(medicineRepository.findById(amoxicillin.getId()).orElseThrow().getTotalStock()).isEqualTo(20);

        // Duplicate invoice -> 409 Conflict
        assertThat(restTemplate.postForEntity("/api/purchases", req, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // Duplicate batch number -> 409 Conflict
        PurchaseRequest dupBatch = PurchaseRequest.builder()
                .supplierId(supplier2.getId())
                .invoiceNumber("INV-102")
                .purchaseDate(today)
                .items(List.of(PurchaseItemRequest.builder()
                        .medicineId(paracetamol.getId())
                        .batchNumber("b-201")
                        .quantity(10)
                        .unitPurchasePrice(new BigDecimal("15.00"))
                        .sellingPrice(new BigDecimal("22.00"))
                        .expiryDate(today.plusMonths(6))
                        .build()))
                .build();
        assertThat(restTemplate.postForEntity("/api/purchases", dupBatch, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // Past expiry -> 400 Bad Request
        PurchaseRequest pastExpiry = PurchaseRequest.builder()
                .supplierId(supplier2.getId())
                .invoiceNumber("INV-103")
                .purchaseDate(today)
                .items(List.of(PurchaseItemRequest.builder()
                        .medicineId(paracetamol.getId())
                        .batchNumber("B-PAST")
                        .quantity(10)
                        .unitPurchasePrice(new BigDecimal("15.00"))
                        .sellingPrice(new BigDecimal("22.00"))
                        .expiryDate(today.minusDays(1))
                        .build()))
                .build();
        assertThat(restTemplate.postForEntity("/api/purchases", pastExpiry, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        // Filter by supplierId
        assertThat(restTemplate.getForEntity(
                "/api/purchases?supplierId=" + supplier1.getId(), PurchaseResponse[].class).getBody()).hasSize(1);
        assertThat(restTemplate.getForEntity(
                "/api/purchases?supplierId=" + supplier2.getId(), PurchaseResponse[].class).getBody()).isEmpty();
        assertThat(restTemplate.getForEntity(
                "/api/purchases/" + created.getBody().getId(), PurchaseResponse.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(restTemplate.getForEntity("/api/purchases/99999", Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @SuppressWarnings("unchecked")
    void fefoSaleSkipsExpiredDeductsEarliestFirstAndRollsBackOnShortStock() {
        LocalDate today = LocalDate.now();

        // Batch 1: EXPIRED (must be skipped!)
        medicineBatchRepository.save(MedicineBatch.builder()
                .medicine(paracetamol)
                .batchNumber("B-EXP")
                .quantityAvailable(30)
                .expiryDate(today.minusDays(5))
                .purchasePrice(new BigDecimal("12.00"))
                .sellingPrice(new BigDecimal("20.00"))
                .status(BatchStatus.EXPIRED)
                .build());

        // Batch 2: ACTIVE expiring in 10 days (qty 5) -> MUST be drained first & marked DEPLETED
        MedicineBatch earliest = medicineBatchRepository.save(MedicineBatch.builder()
                .medicine(paracetamol)
                .batchNumber("B-EARLY")
                .quantityAvailable(5)
                .expiryDate(today.plusDays(10))
                .purchasePrice(new BigDecimal("14.00"))
                .sellingPrice(new BigDecimal("20.00"))
                .status(BatchStatus.ACTIVE)
                .build());

        // Batch 3: ACTIVE expiring in 180 days (qty 20) -> MUST provide remaining 7
        MedicineBatch later = medicineBatchRepository.save(MedicineBatch.builder()
                .medicine(paracetamol)
                .batchNumber("B-LATE")
                .quantityAvailable(20)
                .expiryDate(today.plusDays(180))
                .purchasePrice(new BigDecimal("15.00"))
                .sellingPrice(new BigDecimal("25.00"))
                .status(BatchStatus.ACTIVE)
                .build());

        // Amoxicillin has only 5 active units
        medicineBatchRepository.save(MedicineBatch.builder()
                .medicine(amoxicillin)
                .batchNumber("AMX-1")
                .quantityAvailable(5)
                .expiryDate(today.plusDays(90))
                .purchasePrice(new BigDecimal("70.00"))
                .sellingPrice(new BigDecimal("100.00"))
                .status(BatchStatus.ACTIVE)
                .build());

        paracetamol.setTotalStock(25);
        medicineRepository.save(paracetamol);
        amoxicillin.setTotalStock(5);
        medicineRepository.save(amoxicillin);

        // Execute FEFO sale for 12 units of Paracetamol
        SaleRequest saleReq = SaleRequest.builder()
                .customerName("Anil")
                .customerPhone("9876543210")
                .paymentMethod(PaymentMethod.UPI)
                .items(List.of(SaleItemRequest.builder().medicineId(paracetamol.getId()).quantity(12).build()))
                .build();

        ResponseEntity<SaleResponse> saleRes = restTemplate.postForEntity("/api/sales", saleReq, SaleResponse.class);
        assertThat(saleRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        SaleResponse sale = saleRes.getBody();
        assertThat(sale).isNotNull();
        assertThat(sale.getReceiptNumber()).matches("^RCP-\\d{8}-[A-Z0-9]{4}$");
        // Total: (5 * 20.00) + (7 * 25.00) = 100.00 + 175.00 = 275.00
        assertThat(sale.getTotalAmount()).isEqualByComparingTo("275.00");
        assertThat(sale.getItems()).hasSize(2);
        assertThat(sale.getItems().get(0).getBatchNumber()).isEqualTo("B-EARLY");
        assertThat(sale.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(sale.getItems().get(1).getBatchNumber()).isEqualTo("B-LATE");
        assertThat(sale.getItems().get(1).getQuantity()).isEqualTo(7);

        // Verify batch statuses & medicine totalStock
        MedicineBatch earliestAfter = medicineBatchRepository.findById(earliest.getId()).orElseThrow();
        assertThat(earliestAfter.getQuantityAvailable()).isZero();
        assertThat(earliestAfter.getStatus()).isEqualTo(BatchStatus.DEPLETED);

        MedicineBatch laterAfter = medicineBatchRepository.findById(later.getId()).orElseThrow();
        assertThat(laterAfter.getQuantityAvailable()).isEqualTo(13);
        assertThat(laterAfter.getStatus()).isEqualTo(BatchStatus.ACTIVE);

        assertThat(medicineRepository.findById(paracetamol.getId()).orElseThrow().getTotalStock()).isEqualTo(13);

        // Insufficient stock on 2nd item must roll back 1st item too!
        SaleRequest badSale = SaleRequest.builder()
                .customerName("Rollback Test")
                .paymentMethod(PaymentMethod.CASH)
                .items(List.of(
                        SaleItemRequest.builder().medicineId(paracetamol.getId()).quantity(3).build(),
                        SaleItemRequest.builder().medicineId(amoxicillin.getId()).quantity(99).build()
                ))
                .build();

        ResponseEntity<Map> badRes = restTemplate.postForEntity("/api/sales", badSale, Map.class);
        assertThat(badRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(badRes.getBody()).containsEntry("error", "Insufficient Stock");

        // Paracetamol MUST still have 13 (atomic rollback confirmed)
        assertThat(medicineRepository.findById(paracetamol.getId()).orElseThrow().getTotalStock()).isEqualTo(13);
        assertThat(saleRepository.count()).isEqualTo(1);
        assertThat(restTemplate.getForEntity("/api/sales", SaleResponse[].class).getBody()).hasSize(1);
        assertThat(restTemplate.getForEntity("/api/sales/" + sale.getId(), SaleResponse.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void expiryCheckJobAndAlertSummaryWorkEndToEnd() {
        LocalDate today = LocalDate.now();

        // Simulate a past-date batch that is still ACTIVE (before midnight scheduler runs)
        MedicineBatch overdue = medicineBatchRepository.save(MedicineBatch.builder()
                .medicine(paracetamol)
                .batchNumber("B-OVERDUE")
                .quantityAvailable(10)
                .expiryDate(today.minusDays(2))
                .purchasePrice(new BigDecimal("10.00"))
                .sellingPrice(new BigDecimal("20.00"))
                .status(BatchStatus.ACTIVE)
                .build());

        // Expiring soon batch (within 30 days)
        medicineBatchRepository.save(MedicineBatch.builder()
                .medicine(amoxicillin)
                .batchNumber("AMX-SOON")
                .quantityAvailable(8)
                .expiryDate(today.plusDays(12))
                .purchasePrice(new BigDecimal("70.00"))
                .sellingPrice(new BigDecimal("100.00"))
                .status(BatchStatus.ACTIVE)
                .build());

        paracetamol.setTotalStock(10);
        medicineRepository.save(paracetamol);
        amoxicillin.setTotalStock(8);
        medicineRepository.save(amoxicillin);

        // Run manual expiry check
        ResponseEntity<Map> check1 = restTemplate.postForEntity("/api/alerts/run-expiry-check", null, Map.class);
        assertThat(check1.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(check1.getBody()).containsEntry("newlyExpiredBatches", 1);

        assertThat(medicineBatchRepository.findById(overdue.getId()).orElseThrow().getStatus())
                .isEqualTo(BatchStatus.EXPIRED);
        assertThat(medicineRepository.findById(paracetamol.getId()).orElseThrow().getTotalStock()).isZero();

        // Re-running is idempotent
        ResponseEntity<Map> check2 = restTemplate.postForEntity("/api/alerts/run-expiry-check", null, Map.class);
        assertThat(check2.getBody()).containsEntry("newlyExpiredBatches", 0);

        // Summary KPIs
        AlertSummaryResponse summary = restTemplate
                .getForEntity("/api/alerts/summary", AlertSummaryResponse.class).getBody();
        assertThat(summary).isNotNull();
        assertThat(summary.getTotalMedicines()).isEqualTo(2);
        // Only AMX-SOON (8 * 100.00 = 800.00) is active & non-expired
        assertThat(summary.getTotalStockValue()).isEqualByComparingTo("800.00");
        assertThat(summary.getLowStockCount()).isEqualTo(2); // para 0<=20, amox 8<=10
        assertThat(summary.getExpiringSoonCount()).isEqualTo(1);
        assertThat(summary.getExpiredCount()).isEqualTo(1);

        assertThat(restTemplate.getForEntity("/api/alerts/low-stock", MedicineResponse[].class).getBody()).hasSize(2);
        assertThat(restTemplate.getForEntity("/api/alerts/expiring?days=30", MedicineBatchResponse[].class).getBody()).hasSize(1);
        assertThat(restTemplate.getForEntity("/api/alerts/expired", MedicineBatchResponse[].class).getBody()).hasSize(1);
    }
}
