package com.medistock.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medistock.config.CorsConfig;
import com.medistock.dto.SupplierRequest;
import com.medistock.dto.SupplierResponse;
import com.medistock.exception.GlobalExceptionHandler;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.service.SupplierService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SupplierController.class)
@Import({CorsConfig.class, GlobalExceptionHandler.class})
class SupplierControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SupplierService supplierService;

    @Test
    void getAllWithOptionalSearchDelegatesToService() throws Exception {
        when(supplierService.findAll("medcore")).thenReturn(List.of(
                SupplierResponse.builder()
                        .id(1L)
                        .name("MedCore Distributors")
                        .contactPerson("Ravi Kumar")
                        .phone("9876543210")
                        .email("sales@medcore.in")
                        .address("Hyderabad")
                        .build()
        ));

        mockMvc.perform(get("/api/suppliers").param("search", "medcore"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("MedCore Distributors"));
    }

    @Test
    void createInvalidSupplierReturns400WithExactBlueprintShape() throws Exception {
        SupplierRequest req = SupplierRequest.builder()
                .name("")
                .phone("")
                .email("invalid-email")
                .build();

        mockMvc.perform(post("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.message").value("Invalid input fields"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.path").value("/api/suppliers"));
    }

    @Test
    void updateMissingSupplierReturns404() throws Exception {
        SupplierRequest req = SupplierRequest.builder().name("MedCore").phone("9876543210").build();
        when(supplierService.update(eq(99L), any(SupplierRequest.class)))
                .thenThrow(new ResourceNotFoundException("Supplier", 99L));

        mockMvc.perform(put("/api/suppliers/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204() throws Exception {
        doNothing().when(supplierService).delete(1L);
        mockMvc.perform(delete("/api/suppliers/1")).andExpect(status().isNoContent());
    }
}
