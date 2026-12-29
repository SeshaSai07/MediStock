package com.medistock.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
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
import com.medistock.dto.CategoryRequest;
import com.medistock.dto.CategoryResponse;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.exception.GlobalExceptionHandler;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.service.CategoryService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CategoryController.class)
@Import({CorsConfig.class, GlobalExceptionHandler.class})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void getAllReturnsCategories() throws Exception {
        when(categoryService.findAll()).thenReturn(List.of(
                CategoryResponse.builder().id(1L).name("Antibiotics").description("Bacterial infection meds").build()
        ));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Antibiotics"));
    }

    @Test
    void getByIdNotFoundReturns404() throws Exception {
        when(categoryService.findById(99L)).thenThrow(new ResourceNotFoundException("Category", 99L));

        mockMvc.perform(get("/api/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Category not found with id: 99"));
    }

    @Test
    void createValidReturns201() throws Exception {
        CategoryRequest req = CategoryRequest.builder().name("Antibiotics").description("Bacterial infection meds").build();
        when(categoryService.create(any(CategoryRequest.class)))
                .thenReturn(CategoryResponse.builder().id(1L).name("Antibiotics").description("Bacterial infection meds").build());

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/categories/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createBlankOrTooShortNameReturns400WithExactBlueprintShape() throws Exception {
        CategoryRequest blank = CategoryRequest.builder().name("   ").build();
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blank)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.message").value("Invalid input fields"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.path").value("/api/categories"));

        CategoryRequest tooShort = CategoryRequest.builder().name("A").build();
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tooShort)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void createDuplicateReturns409() throws Exception {
        when(categoryService.create(any(CategoryRequest.class)))
                .thenThrow(new DuplicateResourceException("Category already exists with name: Antibiotics"));

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CategoryRequest.builder().name("Antibiotics").build())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateReturns200() throws Exception {
        CategoryRequest req = CategoryRequest.builder().name("Vitamins").description("Supplements").build();
        when(categoryService.update(eq(1L), any(CategoryRequest.class)))
                .thenReturn(CategoryResponse.builder().id(1L).name("Vitamins").description("Supplements").build());

        mockMvc.perform(put("/api/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Vitamins"));
    }

    @Test
    void deleteReturns204AndMissingReturns404() throws Exception {
        doNothing().when(categoryService).delete(1L);
        mockMvc.perform(delete("/api/categories/1")).andExpect(status().isNoContent());

        doThrow(new ResourceNotFoundException("Category", 99L)).when(categoryService).delete(99L);
        mockMvc.perform(delete("/api/categories/99")).andExpect(status().isNotFound());
    }
}
