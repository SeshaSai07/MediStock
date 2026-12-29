package com.medistock.service;

import com.medistock.dto.SupplierRequest;
import com.medistock.dto.SupplierResponse;
import com.medistock.entity.Supplier;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.repository.SupplierRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public List<SupplierResponse> findAll(String search) {
        List<Supplier> suppliers = (search == null || search.isBlank())
                ? supplierRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                : supplierRepository.search(search.trim());
        return suppliers.stream().map(this::toResponse).toList();
    }

    public SupplierResponse findById(Long id) {
        return toResponse(getSupplierOrThrow(id));
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        String normalizedEmail = normalizeOptional(request.getEmail());
        if (normalizedEmail != null && supplierRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Supplier already exists with email: " + normalizedEmail);
        }

        Supplier supplier = Supplier.builder()
                .name(request.getName().trim())
                .contactPerson(normalizeOptional(request.getContactPerson()))
                .phone(request.getPhone().trim())
                .email(normalizedEmail)
                .address(normalizeOptional(request.getAddress()))
                .build();

        return toResponse(supplierRepository.save(supplier));
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = getSupplierOrThrow(id);
        String normalizedEmail = normalizeOptional(request.getEmail());

        if (normalizedEmail != null && supplierRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateResourceException("Supplier already exists with email: " + normalizedEmail);
        }

        supplier.setName(request.getName().trim());
        supplier.setContactPerson(normalizeOptional(request.getContactPerson()));
        supplier.setPhone(request.getPhone().trim());
        supplier.setEmail(normalizedEmail);
        supplier.setAddress(normalizeOptional(request.getAddress()));

        return toResponse(supplierRepository.save(supplier));
    }

    @Transactional
    public void delete(Long id) {
        Supplier supplier = getSupplierOrThrow(id);
        supplierRepository.delete(supplier);
    }

    private Supplier getSupplierOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SupplierResponse toResponse(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .name(supplier.getName())
                .contactPerson(supplier.getContactPerson())
                .phone(supplier.getPhone())
                .email(supplier.getEmail())
                .address(supplier.getAddress())
                .createdAt(supplier.getCreatedAt())
                .updatedAt(supplier.getUpdatedAt())
                .build();
    }
}
