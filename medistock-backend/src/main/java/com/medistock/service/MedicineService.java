package com.medistock.service;

import com.medistock.dto.MedicineRequest;
import com.medistock.dto.MedicineResponse;
import com.medistock.entity.Category;
import com.medistock.entity.Medicine;
import com.medistock.exception.DuplicateResourceException;
import com.medistock.exception.ResourceNotFoundException;
import com.medistock.repository.CategoryRepository;
import com.medistock.repository.MedicineBatchRepository;
import com.medistock.repository.MedicineRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MedicineService {

    private final MedicineRepository medicineRepository;
    private final CategoryRepository categoryRepository;
    private final MedicineBatchRepository medicineBatchRepository;

    public List<MedicineResponse> findAll(String search, Long categoryId) {
        String term = (search == null || search.isBlank()) ? null : search.trim();
        List<Medicine> medicines;

        if (term != null && categoryId != null) {
            medicines = medicineRepository
                    .findByNameContainingIgnoreCaseOrGenericNameContainingIgnoreCase(term, term)
                    .stream()
                    .filter(medicine -> medicine.getCategory().getId().equals(categoryId))
                    .toList();
        } else if (term != null) {
            medicines = medicineRepository
                    .findByNameContainingIgnoreCaseOrGenericNameContainingIgnoreCase(term, term);
        } else if (categoryId != null) {
            medicines = medicineRepository.findByCategoryId(categoryId);
        } else {
            medicines = medicineRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
        }

        return medicines.stream().map(this::toResponse).toList();
    }

    public MedicineResponse findById(Long id) {
        return toResponse(getMedicineOrThrow(id));
    }

    public List<MedicineResponse> findLowStock() {
        return medicineRepository.findLowStockMedicines().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MedicineResponse create(MedicineRequest request) {
        String normalizedName = request.getName().trim();
        if (medicineRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Medicine already exists with name: " + normalizedName);
        }

        Category category = getCategoryOrThrow(request.getCategoryId());

        Medicine medicine = Medicine.builder()
                .name(normalizedName)
                .genericName(normalizeOptional(request.getGenericName()))
                .manufacturer(normalizeOptional(request.getManufacturer()))
                .category(category)
                .unitPrice(request.getUnitPrice())
                .reorderLevel(request.getReorderLevel())
                .totalStock(0)
                .build();

        return toResponse(medicineRepository.save(medicine));
    }

    @Transactional
    public MedicineResponse update(Long id, MedicineRequest request) {
        Medicine medicine = getMedicineOrThrow(id);
        String normalizedName = request.getName().trim();

        if (medicineRepository.existsByNameIgnoreCaseAndIdNot(normalizedName, id)) {
            throw new DuplicateResourceException("Medicine already exists with name: " + normalizedName);
        }

        Category category = getCategoryOrThrow(request.getCategoryId());

        medicine.setName(normalizedName);
        medicine.setGenericName(normalizeOptional(request.getGenericName()));
        medicine.setManufacturer(normalizeOptional(request.getManufacturer()));
        medicine.setCategory(category);
        medicine.setUnitPrice(request.getUnitPrice());
        medicine.setReorderLevel(request.getReorderLevel());

        return toResponse(medicineRepository.save(medicine));
    }

    @Transactional
    public void delete(Long id) {
        Medicine medicine = getMedicineOrThrow(id);
        if (medicineBatchRepository.existsByMedicineId(id)) {
            throw new DuplicateResourceException(
                    "Cannot delete medicine with id " + id + " because linked batches exist");
        }
        medicineRepository.delete(medicine);
    }

    private Medicine getMedicineOrThrow(Long id) {
        return medicineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medicine", id));
    }

    private Category getCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private MedicineResponse toResponse(Medicine medicine) {
        return MedicineResponse.builder()
                .id(medicine.getId())
                .name(medicine.getName())
                .genericName(medicine.getGenericName())
                .manufacturer(medicine.getManufacturer())
                .categoryId(medicine.getCategory().getId())
                .categoryName(medicine.getCategory().getName())
                .unitPrice(medicine.getUnitPrice())
                .reorderLevel(medicine.getReorderLevel())
                .totalStock(medicine.getTotalStock())
                .lowStock(medicine.getTotalStock() <= medicine.getReorderLevel())
                .createdAt(medicine.getCreatedAt())
                .updatedAt(medicine.getUpdatedAt())
                .build();
    }
}
