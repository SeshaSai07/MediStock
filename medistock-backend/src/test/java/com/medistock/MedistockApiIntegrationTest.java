package com.medistock;

import static org.assertj.core.api.Assertions.assertThat;

import com.medistock.dto.CategoryRequest;
import com.medistock.dto.CategoryResponse;
import com.medistock.dto.SupplierRequest;
import com.medistock.dto.SupplierResponse;
import com.medistock.repository.CategoryRepository;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MedistockApiIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @BeforeEach
    void cleanDatabase() {
        categoryRepository.deleteAll();
        supplierRepository.deleteAll();
    }

    @Test
    void categoryFullCrudAndErrorHandlingWorkEndToEnd() {
        // 1. Initial empty GET
        ResponseEntity<CategoryResponse[]> initialList =
                restTemplate.getForEntity("/api/categories", CategoryResponse[].class);
        assertThat(initialList.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(initialList.getBody()).isEmpty();

        // 2. POST valid category (with whitespace to test trimming & blank description normalization)
        CategoryRequest createReq = CategoryRequest.builder()
                .name("  Antibiotics  ")
                .description("   ")
                .build();
        ResponseEntity<CategoryResponse> createdRes =
                restTemplate.postForEntity("/api/categories", createReq, CategoryResponse.class);
        assertThat(createdRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createdRes.getHeaders().getLocation()).isNotNull();
        CategoryResponse created = createdRes.getBody();
        assertThat(created).isNotNull();
        assertThat(created.getId()).isNotNull();
        assertThat(created.getName()).isEqualTo("Antibiotics");
        assertThat(created.getDescription()).isNull();
        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getUpdatedAt()).isNotNull();

        Long id = created.getId();

        // 3. POST duplicate name (case-insensitive) -> 409 Conflict
        ResponseEntity<Map> dupRes = restTemplate.postForEntity(
                "/api/categories",
                CategoryRequest.builder().name("antibiotics").build(),
                Map.class);
        assertThat(dupRes.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(dupRes.getBody()).containsEntry("status", 409);

        // 4. POST invalid blank name -> 400 Bad Request with fieldErrors
        ResponseEntity<Map> invalidRes = restTemplate.postForEntity(
                "/api/categories",
                CategoryRequest.builder().name("   ").description("bad").build(),
                Map.class);
        assertThat(invalidRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalidRes.getBody()).containsEntry("status", 400);
        assertThat((Map<String, Object>) invalidRes.getBody().get("fieldErrors")).containsKey("name");

        // 5. GET all & GET by ID
        ResponseEntity<CategoryResponse[]> listAfterCreate =
                restTemplate.getForEntity("/api/categories", CategoryResponse[].class);
        assertThat(listAfterCreate.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listAfterCreate.getBody()).hasSize(1);

        ResponseEntity<CategoryResponse> getOne =
                restTemplate.getForEntity("/api/categories/" + id, CategoryResponse.class);
        assertThat(getOne.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getOne.getBody().getName()).isEqualTo("Antibiotics");

        // 6. GET missing ID -> 404 Not Found
        ResponseEntity<Map> getMissing =
                restTemplate.getForEntity("/api/categories/99999", Map.class);
        assertThat(getMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getMissing.getBody()).containsEntry("status", 404);

        // 7. GET invalid path variable type -> 400 Bad Request
        ResponseEntity<Map> getInvalidId =
                restTemplate.getForEntity("/api/categories/abc", Map.class);
        assertThat(getInvalidId.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // 8. PUT update (keeping same name, different case + adding description)
        CategoryRequest updateReq = CategoryRequest.builder()
                .name("ANTIBIOTICS")
                .description("Prescription bacterial treatments")
                .build();
        ResponseEntity<CategoryResponse> updatedRes = restTemplate.exchange(
                "/api/categories/" + id,
                HttpMethod.PUT,
                new HttpEntity<>(updateReq),
                CategoryResponse.class);
        assertThat(updatedRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updatedRes.getBody().getName()).isEqualTo("ANTIBIOTICS");
        assertThat(updatedRes.getBody().getDescription()).isEqualTo("Prescription bacterial treatments");

        // 9. PUT duplicate name against another record -> 409 Conflict
        CategoryResponse second = restTemplate.postForEntity(
                "/api/categories",
                CategoryRequest.builder().name("Vitamins").build(),
                CategoryResponse.class).getBody();
        ResponseEntity<Map> updateDup = restTemplate.exchange(
                "/api/categories/" + second.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(CategoryRequest.builder().name("antibiotics").build()),
                Map.class);
        assertThat(updateDup.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 10. PUT missing ID -> 404 Not Found
        ResponseEntity<Map> updateMissing = restTemplate.exchange(
                "/api/categories/99999",
                HttpMethod.PUT,
                new HttpEntity<>(CategoryRequest.builder().name("Painkillers").build()),
                Map.class);
        assertThat(updateMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // 11. DELETE existing -> 204 No Content, then GET -> 404 Not Found
        ResponseEntity<Void> deleteRes = restTemplate.exchange(
                "/api/categories/" + id,
                HttpMethod.DELETE,
                HttpEntity.EMPTY,
                Void.class);
        assertThat(deleteRes.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<Map> getAfterDelete =
                restTemplate.getForEntity("/api/categories/" + id, Map.class);
        assertThat(getAfterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // 12. DELETE missing -> 404 Not Found
        ResponseEntity<Map> deleteMissing = restTemplate.exchange(
                "/api/categories/99999",
                HttpMethod.DELETE,
                HttpEntity.EMPTY,
                Map.class);
        assertThat(deleteMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // 13. Malformed JSON -> 400 Bad Request
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> malformedRes = restTemplate.postForEntity(
                "/api/categories",
                new HttpEntity<>("{invalid json", jsonHeaders),
                Map.class);
        assertThat(malformedRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(malformedRes.getBody()).containsEntry("message", "Malformed JSON request body");
    }

    @Test
    void supplierFullCrudAndErrorHandlingWorkEndToEnd() {
        // 1. Initial empty GET
        ResponseEntity<SupplierResponse[]> initialList =
                restTemplate.getForEntity("/api/suppliers", SupplierResponse[].class);
        assertThat(initialList.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(initialList.getBody()).isEmpty();

        // 2. POST valid supplier
        SupplierRequest req1 = SupplierRequest.builder()
                .name("MedLife Distributors")
                .contactPerson("Asha Patel")
                .phone("+91-9876543210")
                .email("orders@medlife.example")
                .address("12 Pharma Park, Bengaluru")
                .build();
        ResponseEntity<SupplierResponse> createdRes =
                restTemplate.postForEntity("/api/suppliers", req1, SupplierResponse.class);
        assertThat(createdRes.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createdRes.getHeaders().getLocation()).isNotNull();
        SupplierResponse created = createdRes.getBody();
        assertThat(created).isNotNull();
        assertThat(created.getId()).isNotNull();
        assertThat(created.getEmail()).isEqualTo("orders@medlife.example");

        Long id = created.getId();

        // 3. POST duplicate email (case-insensitive) -> 409 Conflict
        SupplierRequest dupEmail = SupplierRequest.builder()
                .name("Other Pharma")
                .phone("+91-9000000000")
                .email("ORDERS@medlife.example")
                .build();
        ResponseEntity<Map> dupRes =
                restTemplate.postForEntity("/api/suppliers", dupEmail, Map.class);
        assertThat(dupRes.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 4. POST two suppliers with blank email -> both 201 (normalized to null, no unique conflict)
        ResponseEntity<SupplierResponse> blankEmail1 = restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder().name("Walk-in 1").phone("555-0101").email("   ").build(),
                SupplierResponse.class);
        ResponseEntity<SupplierResponse> blankEmail2 = restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder().name("Walk-in 2").phone("555-0102").email("").build(),
                SupplierResponse.class);
        assertThat(blankEmail1.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(blankEmail1.getBody().getEmail()).isNull();
        assertThat(blankEmail2.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(blankEmail2.getBody().getEmail()).isNull();

        // 5. POST invalid supplier -> 400 Bad Request with field errors
        ResponseEntity<Map> invalidRes = restTemplate.postForEntity(
                "/api/suppliers",
                SupplierRequest.builder().name("").phone("").email("not-an-email").build(),
                Map.class);
        assertThat(invalidRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        @SuppressWarnings("unchecked")
        Map<String, Object> fieldErrors = (Map<String, Object>) invalidRes.getBody().get("fieldErrors");
        assertThat(fieldErrors).containsKeys("name", "phone", "email");

        // 6. GET all & GET by ID
        ResponseEntity<SupplierResponse[]> list =
                restTemplate.getForEntity("/api/suppliers", SupplierResponse[].class);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(list.getBody()).hasSize(3);

        ResponseEntity<SupplierResponse> getOne =
                restTemplate.getForEntity("/api/suppliers/" + id, SupplierResponse.class);
        assertThat(getOne.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getOne.getBody().getName()).isEqualTo("MedLife Distributors");

        // 7. PUT update
        SupplierRequest updateReq = SupplierRequest.builder()
                .name("MedLife Distributors Pvt Ltd")
                .contactPerson("Rohan Rao")
                .phone("+91-9876543211")
                .email("orders@medlife.example")
                .address("14 Pharma Park, Bengaluru")
                .build();
        ResponseEntity<SupplierResponse> updatedRes = restTemplate.exchange(
                "/api/suppliers/" + id,
                HttpMethod.PUT,
                new HttpEntity<>(updateReq),
                SupplierResponse.class);
        assertThat(updatedRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updatedRes.getBody().getContactPerson()).isEqualTo("Rohan Rao");

        // 8. PUT missing ID -> 404
        ResponseEntity<Map> updateMissing = restTemplate.exchange(
                "/api/suppliers/99999",
                HttpMethod.PUT,
                new HttpEntity<>(updateReq),
                Map.class);
        assertThat(updateMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // 9. DELETE existing -> 204, then GET -> 404
        ResponseEntity<Void> deleteRes = restTemplate.exchange(
                "/api/suppliers/" + id,
                HttpMethod.DELETE,
                HttpEntity.EMPTY,
                Void.class);
        assertThat(deleteRes.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<Map> getMissing =
                restTemplate.getForEntity("/api/suppliers/" + id, Map.class);
        assertThat(getMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void corsAllowsViteOriginOnActualAndPreflightRequests() {
        HttpHeaders preflightHeaders = new HttpHeaders();
        preflightHeaders.setOrigin("http://localhost:5173");
        preflightHeaders.add("Access-Control-Request-Method", "POST");
        preflightHeaders.add("Access-Control-Request-Headers", "content-type");

        ResponseEntity<Void> preflightRes = restTemplate.exchange(
                "/api/categories",
                HttpMethod.OPTIONS,
                new HttpEntity<>(preflightHeaders),
                Void.class);
        assertThat(preflightRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(preflightRes.getHeaders().getAccessControlAllowOrigin())
                .isEqualTo("http://localhost:5173");

        HttpHeaders getHeaders = new HttpHeaders();
        getHeaders.setOrigin("http://localhost:5173");
        ResponseEntity<String> getRes = restTemplate.exchange(
                "/api/categories",
                HttpMethod.GET,
                new HttpEntity<>(getHeaders),
                String.class);
        assertThat(getRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getRes.getHeaders().getAccessControlAllowOrigin())
                .isEqualTo("http://localhost:5173");
    }
}
