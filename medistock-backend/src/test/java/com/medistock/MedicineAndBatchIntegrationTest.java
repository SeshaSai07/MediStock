package com.medistock;

import static org.assertj.core.api.Assertions.assertThat;

import com.medistock.config.DataSeeder;
import com.medistock.dto.MedicineBatchRequest;
import com.medistock.dto.MedicineBatchResponse;
import com.medistock.dto.MedicineRequest;
import com.medistock.dto.MedicineResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.entity.Category;
import com.medistock.repository.CategoryRepository;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.PurchaseRepository;
import com.medistock.repository.SaleRepository;
import com.medistock.repository.SupplierRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MedicineAndBatchIntegrationTest {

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

    @BeforeEach
    void cleanDatabase() {
        saleRepository.deleteAll();
        purchaseRepository.deleteAll();
        medicineBatchRepository.deleteAll();
        medicineRepository.deleteAll();
        categoryRepository.deleteAll();
        supplierRepository.deleteAll();
    }

    @Test
    @SuppressWarnings("unchecked")
    void medicineCrudAndSearchAndCategoryFilterWorkEndToEnd() {
        Category painRelief = categoryRepository.save(Category.builder().name("Pain Relief").build());
        Category antibiotics = categoryRepository.save(Category.builder().name("Antibiotics").build());

        // Missing category -> 404
        ResponseEntity<Map> missingCat = restTemplate.postForEntity(
                "/api/medicines",
                MedicineRequest.builder()
                        .name("Orphan Med")
                        .categoryId(99999L)
                        .unitPrice(new BigDecimal("10.00"))
                        .reorderLevel(5)
                        .build(),
                Map.class);
        assertThat(missingCat.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // Create Paracetamol
        ResponseEntity<MedicineResponse> createdRes = restTemplate.postForEntity(
                "/api/medicines",
                MedicineRequest.builder()
                        .name("Paracetamol 500mg")
                        .genericName("Acetaminophen")
                        .manufacturer("Cipla")
                        .categoryId(painRelief.getId())
                        .unitPrice(new BigDecimal("25.00"))
                        .reorderLevel(20)
                        .build(),
                MedicineResponse.class);
        assertThat(createdRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        MedicineResponse created = createdRes.getBody();
        assertThat(created).isNotNull();
        assertThat(created.getTotalStock()).isZero();
        assertThat(created.isLowStock()).isTrue();
        assertThat(created.getCategoryName()).isEqualTo("Pain Relief");

        Long medId = created.getId();

        // Duplicate name -> 409
        ResponseEntity<Map> dup = restTemplate.postForEntity(
                "/api/medicines",
                MedicineRequest.builder()
                        .name("paracetamol 500mg")
                        .categoryId(painRelief.getId())
                        .unitPrice(new BigDecimal("25.00"))
                        .reorderLevel(10)
                        .build(),
                Map.class);
        assertThat(dup.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Invalid payload -> 400 with fieldErrors
        ResponseEntity<Map> invalid = restTemplate.postForEntity(
                "/api/medicines",
                MedicineRequest.builder()
                        .name("")
                        .categoryId(painRelief.getId())
                        .unitPrice(new BigDecimal("0.00"))
                        .reorderLevel(-1)
                        .build(),
                Map.class);
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalid.getBody()).containsEntry("error", "Validation Failed");
        assertThat((Map<String, Object>) invalid.getBody().get("fieldErrors"))
                .containsKeys("name", "unitPrice", "reorderLevel");

        // Second medicine in different category
        restTemplate.postForEntity(
                "/api/medicines",
                MedicineRequest.builder()
                        .name("Amoxicillin 500mg")
                        .genericName("Amoxicillin")
                        .manufacturer("Sun Pharma")
                        .categoryId(antibiotics.getId())
                        .unitPrice(new BigDecimal("120.00"))
                        .reorderLevel(10)
                        .build(),
                MedicineResponse.class);

        // Search by name & generic name & categoryId
        assertThat(restTemplate.getForEntity("/api/medicines?search=para", MedicineResponse[].class).getBody())
                .hasSize(1)
                .extracting(MedicineResponse::getName)
                .containsExactly("Paracetamol 500mg");
        assertThat(restTemplate.getForEntity("/api/medicines?search=aceta", MedicineResponse[].class).getBody())
                .hasSize(1);
        assertThat(restTemplate.getForEntity(
                "/api/medicines?categoryId=" + antibiotics.getId(), MedicineResponse[].class).getBody())
                .hasSize(1)
                .extracting(MedicineResponse::getName)
                .containsExactly("Amoxicillin 500mg");
        assertThat(restTemplate.getForEntity(
                "/api/medicines?search=para&categoryId=" + antibiotics.getId(), MedicineResponse[].class).getBody())
                .isEmpty();

        // Update medicine
        ResponseEntity<MedicineResponse> updated = restTemplate.exchange(
                "/api/medicines/" + medId,
                HttpMethod.PUT,
                new HttpEntity<>(MedicineRequest.builder()
                        .name("Paracetamol 650mg")
                        .genericName("Acetaminophen")
                        .manufacturer("Cipla")
                        .categoryId(painRelief.getId())
                        .unitPrice(new BigDecimal("30.00"))
                        .reorderLevel(25)
                        .build()),
                MedicineResponse.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().getName()).isEqualTo("Paracetamol 650mg");

        // Delete medicine with no batches -> 204
        assertThat(restTemplate.exchange(
                "/api/medicines/" + medId, HttpMethod.DELETE, HttpEntity.EMPTY, Void.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(restTemplate.getForEntity("/api/medicines/" + medId, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void batchCreationStatusRulesStockSyncAndDeleteConflictWorkEndToEnd() {
        Category painRelief = categoryRepository.save(Category.builder().name("Pain Relief").build());
        MedicineResponse med = restTemplate.postForEntity(
                "/api/medicines",
                MedicineRequest.builder()
                        .name("Paracetamol 500mg")
                        .genericName("Acetaminophen")
                        .manufacturer("Cipla")
                        .categoryId(painRelief.getId())
                        .unitPrice(new BigDecimal("25.00"))
                        .reorderLevel(20)
                        .build(),
                MedicineResponse.class).getBody();
        Long medId = med.getId();
        LocalDate today = LocalDate.now();

        // 1. ACTIVE batch (+100)
        ResponseEntity<MedicineBatchResponse> activeRes = restTemplate.postForEntity(
                "/api/medicines/" + medId + "/batches",
                MedicineBatchRequest.builder()
                        .batchNumber("PCM-2026-01")
                        .quantityAvailable(100)
                        .manufacturingDate(today.minusMonths(1))
                        .expiryDate(today.plusMonths(12))
                        .purchasePrice(new BigDecimal("18.00"))
                        .sellingPrice(new BigDecimal("25.00"))
                        .build(),
                MedicineBatchResponse.class);
        assertThat(activeRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(activeRes.getBody().getStatus()).isEqualTo(BatchStatus.ACTIVE);
        assertThat(activeRes.getBody().getDaysUntilExpiry()).isGreaterThan(300);

        // 2. Duplicate batch number -> 409
        ResponseEntity<Map> dupBatch = restTemplate.postForEntity(
                "/api/medicines/" + medId + "/batches",
                MedicineBatchRequest.builder()
                        .batchNumber("pcm-2026-01")
                        .quantityAvailable(10)
                        .expiryDate(today.plusMonths(6))
                        .purchasePrice(new BigDecimal("18.00"))
                        .sellingPrice(new BigDecimal("25.00"))
                        .build(),
                Map.class);
        assertThat(dupBatch.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 3. Invalid dates (manufacturingDate > expiryDate) -> 400
        ResponseEntity<Map> badDates = restTemplate.postForEntity(
                "/api/medicines/" + medId + "/batches",
                MedicineBatchRequest.builder()
                        .batchNumber("PCM-BAD-DATE")
                        .quantityAvailable(10)
                        .manufacturingDate(today.plusDays(10))
                        .expiryDate(today.plusDays(5))
                        .purchasePrice(new BigDecimal("18.00"))
                        .sellingPrice(new BigDecimal("25.00"))
                        .build(),
                Map.class);
        assertThat(badDates.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // 4. EXPIRED batch (must NOT add to totalStock)
        ResponseEntity<MedicineBatchResponse> expiredRes = restTemplate.postForEntity(
                "/api/medicines/" + medId + "/batches",
                MedicineBatchRequest.builder()
                        .batchNumber("PCM-OLD-01")
                        .quantityAvailable(50)
                        .manufacturingDate(today.minusMonths(15))
                        .expiryDate(today.minusDays(10))
                        .purchasePrice(new BigDecimal("15.00"))
                        .sellingPrice(new BigDecimal("22.00"))
                        .build(),
                MedicineBatchResponse.class);
        assertThat(expiredRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(expiredRes.getBody().getStatus()).isEqualTo(BatchStatus.EXPIRED);
        assertThat(expiredRes.getBody().getDaysUntilExpiry()).isEqualTo(-10);

        // 5. DEPLETED batch (qty == 0)
        ResponseEntity<MedicineBatchResponse> depletedRes = restTemplate.postForEntity(
                "/api/medicines/" + medId + "/batches",
                MedicineBatchRequest.builder()
                        .batchNumber("PCM-ZERO-01")
                        .quantityAvailable(0)
                        .expiryDate(today.plusDays(10))
                        .purchasePrice(new BigDecimal("18.00"))
                        .sellingPrice(new BigDecimal("25.00"))
                        .build(),
                MedicineBatchResponse.class);
        assertThat(depletedRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(depletedRes.getBody().getStatus()).isEqualTo(BatchStatus.DEPLETED);

        // 6. Expiring-soon ACTIVE batch (+15 days)
        restTemplate.postForEntity(
                "/api/medicines/" + medId + "/batches",
                MedicineBatchRequest.builder()
                        .batchNumber("PCM-SOON-01")
                        .quantityAvailable(15)
                        .expiryDate(today.plusDays(15))
                        .purchasePrice(new BigDecimal("18.00"))
                        .sellingPrice(new BigDecimal("25.00"))
                        .build(),
                MedicineBatchResponse.class);

        // Check totalStock == 100 + 15 = 115 (EXPIRED 50 and DEPLETED 0 excluded)
        MedicineResponse refreshed = restTemplate.getForEntity("/api/medicines/" + medId, MedicineResponse.class).getBody();
        assertThat(refreshed.getTotalStock()).isEqualTo(115);
        assertThat(refreshed.isLowStock()).isFalse();

        // Check GET /api/medicines/{id}/batches ordered ASC & filtered by status
        MedicineBatchResponse[] allBatches = restTemplate.getForEntity(
                "/api/medicines/" + medId + "/batches", MedicineBatchResponse[].class).getBody();
        assertThat(allBatches).hasSize(4);
        assertThat(allBatches[0].getBatchNumber()).isEqualTo("PCM-OLD-01");
        assertThat(allBatches[3].getBatchNumber()).isEqualTo("PCM-2026-01");

        MedicineBatchResponse[] activeBatches = restTemplate.getForEntity(
                "/api/medicines/" + medId + "/batches?status=ACTIVE", MedicineBatchResponse[].class).getBody();
        assertThat(activeBatches).hasSize(2);

        // Check expiring & expired endpoints
        MedicineBatchResponse[] expiring = restTemplate.getForEntity(
                "/api/batches/expiring?days=30", MedicineBatchResponse[].class).getBody();
        assertThat(expiring).hasSize(1);
        assertThat(expiring[0].getBatchNumber()).isEqualTo("PCM-SOON-01");

        MedicineBatchResponse[] expired = restTemplate.getForEntity(
                "/api/batches/expired", MedicineBatchResponse[].class).getBody();
        assertThat(expired).hasSize(1);
        assertThat(expired[0].getBatchNumber()).isEqualTo("PCM-OLD-01");

        // Deleting medicine with linked batches -> 409 Conflict
        ResponseEntity<Map> deleteBlocked = restTemplate.exchange(
                "/api/medicines/" + medId, HttpMethod.DELETE, HttpEntity.EMPTY, Map.class);
        assertThat(deleteBlocked.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void dataSeederIsIdempotentAndPopulatesAllRequiredScenarios() {
        DataSeeder seeder = new DataSeeder(
                categoryRepository, supplierRepository, medicineRepository, medicineBatchRepository);

        seeder.run();
        assertThat(categoryRepository.count()).isEqualTo(3);
        assertThat(supplierRepository.count()).isEqualTo(2);
        assertThat(medicineRepository.count()).isEqualTo(5);
        assertThat(medicineBatchRepository.count()).isEqualTo(6);

        // Running a second time must NOT duplicate rows
        seeder.run();
        assertThat(categoryRepository.count()).isEqualTo(3);
        assertThat(supplierRepository.count()).isEqualTo(2);
        assertThat(medicineRepository.count()).isEqualTo(5);
        assertThat(medicineBatchRepository.count()).isEqualTo(6);

        // Verify alert endpoints against seeded records
        assertThat(restTemplate.getForEntity("/api/batches/low-stock", MedicineResponse[].class).getBody())
                .hasSizeGreaterThanOrEqualTo(1);
        assertThat(restTemplate.getForEntity("/api/batches/expiring?days=20", MedicineBatchResponse[].class).getBody())
                .hasSize(1);
        assertThat(restTemplate.getForEntity("/api/batches/expired", MedicineBatchResponse[].class).getBody())
                .hasSize(1);
        assertThat(restTemplate.getForEntity("/api/medicines?search=para", MedicineResponse[].class).getBody())
                .hasSize(1);
    }
}
