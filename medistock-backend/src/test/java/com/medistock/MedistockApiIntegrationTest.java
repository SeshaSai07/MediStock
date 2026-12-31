package com.medistock;

import static org.assertj.core.api.Assertions.assertThat;

import com.medistock.dto.CategoryRequest;
import com.medistock.dto.CategoryResponse;
import com.medistock.dto.SupplierRequest;
import com.medistock.dto.SupplierResponse;
import com.medistock.repository.CategoryRepository;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.PurchaseRepository;
import com.medistock.repository.SaleRepository;
import com.medistock.repository.SupplierRepository;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MedistockApiIntegrationTest {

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
    void healthEndpointReturnsUpAndCorsHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setOrigin("http://localhost:5173");

        ResponseEntity<Map> res = restTemplate.exchange(
                "/api/health", HttpMethod.GET, new HttpEntity<>(headers), Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://localhost:5173");
        assertThat(res.getBody()).containsEntry("status", "UP");
        assertThat(res.getBody()).containsEntry("service", "MediStock API");
    }

    @Test
    @SuppressWarnings("unchecked")
    void categoryFullCrudWorksEndToEnd() {
        ResponseEntity<CategoryResponse> created = restTemplate.postForEntity(
                "/api/categories",
                CategoryRequest.builder().name("Antibiotics").description("Bacterial infection meds").build(),
                CategoryResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id = created.getBody().getId();

        // Duplicate name -> 409 Conflict
        ResponseEntity<Map> dup = restTemplate.postForEntity(
                "/api/categories",
                CategoryRequest.builder().name("antibiotics").build(),
                Map.class);
        assertThat(dup.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Min length violation -> 400 with exact blueprint shape
        ResponseEntity<Map> invalid = restTemplate.postForEntity(
                "/api/categories",
                CategoryRequest.builder().name("A").build(),
                Map.class);
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalid.getBody()).containsEntry("error", "Validation Failed");
        assertThat(invalid.getBody()).containsEntry("message", "Invalid input fields");
        assertThat((Map<String, Object>) invalid.getBody().get("fieldErrors")).containsKey("name");

        // GET list & by id
        assertThat(restTemplate.getForEntity("/api/categories", CategoryResponse[].class).getBody()).hasSize(1);
        assertThat(restTemplate.getForEntity("/api/categories/" + id, CategoryResponse.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        // PUT update
        ResponseEntity<CategoryResponse> updated = restTemplate.exchange(
                "/api/categories/" + id,
                HttpMethod.PUT,
                new HttpEntity<>(CategoryRequest.builder().name("Antipyretics").description("Fever reducers").build()),
                CategoryResponse.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().getName()).isEqualTo("Antipyretics");

        // DELETE -> 204, follow-up GET -> 404
        assertThat(restTemplate.exchange("/api/categories/" + id, HttpMethod.DELETE, HttpEntity.EMPTY, Void.class)
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(restTemplate.getForEntity("/api/categories/" + id, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @SuppressWarnings("unchecked")
    void supplierFullCrudAndSearchWorkEndToEnd() {
        ResponseEntity<SupplierResponse> s1 = restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder()
                        .name("MedCore Distributors")
                        .contactPerson("Ravi Kumar")
                        .phone("9876543210")
                        .email("sales@medcore.in")
                        .address("Hyderabad")
                        .build(),
                SupplierResponse.class);
        assertThat(s1.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id = s1.getBody().getId();

        // Two suppliers with blank/whitespace email -> both succeed (normalized to null)
        assertThat(restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder().name("Alpha Pharma").phone("9000000001").email("   ").build(),
                SupplierResponse.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder().name("Beta Care").phone("9000000002").email("").build(),
                SupplierResponse.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Duplicate email -> 409 Conflict
        assertThat(restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder().name("Dup").phone("9000000003").email("SALES@medcore.in").build(),
                Map.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Search by name, contact person, and no-match
        assertThat(restTemplate.getForEntity("/api/suppliers?search=pharma", SupplierResponse[].class).getBody())
                .hasSize(1)
                .extracting(SupplierResponse::getName)
                .containsExactly("Alpha Pharma");
        assertThat(restTemplate.getForEntity("/api/suppliers?search=ravi", SupplierResponse[].class).getBody())
                .hasSize(1)
                .extracting(SupplierResponse::getName)
                .containsExactly("MedCore Distributors");
        assertThat(restTemplate.getForEntity("/api/suppliers?search=nomatch", SupplierResponse[].class).getBody())
                .isEmpty();

        // PUT update & DELETE -> 204
        ResponseEntity<SupplierResponse> updated = restTemplate.exchange(
                "/api/suppliers/" + id,
                HttpMethod.PUT,
                new HttpEntity<>(SupplierRequest.builder()
                        .name("MedCore Distributors Pvt Ltd")
                        .contactPerson("Ravi Kumar")
                        .phone("9876543211")
                        .email("sales@medcore.in")
                        .address("Hyderabad")
                        .build()),
                SupplierResponse.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().getPhone()).isEqualTo("9876543211");

        assertThat(restTemplate.exchange("/api/suppliers/" + id, HttpMethod.DELETE, HttpEntity.EMPTY, Void.class)
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(restTemplate.getForEntity("/api/suppliers/" + id, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
