package com.medistock.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
    void getAllReturnsSuppliers() throws Exception {
        when(supplierService.findAll()).thenReturn(List.of(
                SupplierResponse.builder()
                        .id(1L)
                        .name("MedLife Distributors")
                        .contactPerson("Asha Patel")
                        .phone("+91-9876543210")
                        .email("orders@medlife.example")
                        .address("12 Pharma Park, Bengaluru")
                        .build()
        ));

        mockMvc.perform(get("/api/suppliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("MedLife Distributors"));
    }

    @Test
    void createValidSupplierReturns201() throws Exception {
        SupplierRequest request = SupplierRequest.builder()
                .name("Apex Pharma Supply")
                .contactPerson("Rohan Rao")
                .phone("+91-9123456780")
                .email("sales@apexpharma.example")
                .address("44 Industrial Estate, Pune")
                .build();
        SupplierResponse response = SupplierResponse.builder()
                .id(10L)
                .name("Apex Pharma Supply")
                .contactPerson("Rohan Rao")
                .phone("+91-9123456780")
                .email("sales@apexpharma.example")
                .address("44 Industrial Estate, Pune")
                .build();
        when(supplierService.create(any(SupplierRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/suppliers/10"))
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void createInvalidSupplierReturns400WithFieldErrors() throws Exception {
        SupplierRequest request = SupplierRequest.builder()
                .name("")
                .phone("")
                .email("not-an-email")
                .build();

        mockMvc.perform(post("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void updateMissingSupplierReturns404() throws Exception {
        SupplierRequest request = SupplierRequest.builder()
                .name("Updated Pharma")
                .phone("555-0100")
                .build();
        when(supplierService.update(eq(404L), any(SupplierRequest.class)))
                .thenThrow(new ResourceNotFoundException("Supplier", 404L));

        mockMvc.perform(put("/api/suppliers/404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteSupplierReturns204() throws Exception {
        doNothing().when(supplierService).delete(1L);

        mockMvc.perform(delete("/api/suppliers/1"))
                .andExpect(status().isNoContent());
    }
}
