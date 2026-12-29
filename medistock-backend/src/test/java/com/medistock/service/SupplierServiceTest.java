package com.medistock.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.medistock.dto.SupplierRequest;
import com.medistock.dto.SupplierResponse;
import com.medistock.entity.Supplier;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.repository.SupplierRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

    @Mock
    private SupplierRepository supplierRepository;

    @InjectMocks
    private SupplierService supplierService;

    @Test
    void createNormalizesBlankEmailToNull() {
        SupplierRequest request = SupplierRequest.builder()
                .name("  CarePlus Pharma  ")
                .contactPerson("  ")
                .phone("  +1-555-0199  ")
                .email("   ")
                .address("  Main St  ")
                .build();
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            Supplier saved = inv.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        SupplierResponse response = supplierService.create(request);

        assertThat(response.getId()).isEqualTo(2L);
        assertThat(response.getName()).isEqualTo("CarePlus Pharma");
        assertThat(response.getContactPerson()).isNull();
        assertThat(response.getPhone()).isEqualTo("+1-555-0199");
        assertThat(response.getEmail()).isNull();
        assertThat(response.getAddress()).isEqualTo("Main St");
    }

    @Test
    void createThrowsConflictOnDuplicateEmail() {
        SupplierRequest request = SupplierRequest.builder()
                .name("Dup Pharma")
                .phone("555-0101")
                .email("orders@medlife.example")
                .build();
        when(supplierRepository.existsByEmailIgnoreCase("orders@medlife.example")).thenReturn(true);

        assertThatThrownBy(() -> supplierService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("orders@medlife.example");
    }
}
