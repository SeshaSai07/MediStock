package com.medistock.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medistock.dto.CategoryRequest;
import com.medistock.dto.CategoryResponse;
import com.medistock.entity.Category;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.repository.CategoryRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void createTrimsFieldsAndSavesCategory() {
        CategoryRequest request = CategoryRequest.builder()
                .name("  Vitamins  ")
                .description("   ")
                .build();
        when(categoryRepository.existsByNameIgnoreCase("Vitamins")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category saved = inv.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        CategoryResponse response = categoryService.create(request);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getName()).isEqualTo("Vitamins");
        assertThat(response.getDescription()).isNull();
    }

    @Test
    void createThrowsConflictOnDuplicateName() {
        CategoryRequest request = CategoryRequest.builder().name("Antibiotics").build();
        when(categoryRepository.existsByNameIgnoreCase("Antibiotics")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Antibiotics");
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(categoryRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void deleteRemovesExistingCategory() {
        Category existing = Category.builder().id(3L).name("Syrups").build();
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(existing));

        categoryService.delete(3L);

        verify(categoryRepository).delete(existing);
    }
}
