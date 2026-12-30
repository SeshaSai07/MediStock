package com.medistock.controller;

import com.medistock.dto.MedicineBatchRequest;
import com.medistock.dto.MedicineBatchResponse;
import com.medistock.dto.MedicineRequest;
import com.medistock.dto.MedicineResponse;
import com.medistock.entity.BatchStatus;
import com.medistock.service.MedicineBatchService;
import com.medistock.service.MedicineService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/medicines")
@RequiredArgsConstructor
public class MedicineController {

    private final MedicineService medicineService;
    private final MedicineBatchService medicineBatchService;

    @GetMapping
    public ResponseEntity<List<MedicineResponse>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId) {
        return ResponseEntity.ok(medicineService.findAll(search, categoryId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MedicineResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(medicineService.findById(id));
    }

    @PostMapping
    public ResponseEntity<MedicineResponse> create(@Valid @RequestBody MedicineRequest request) {
        MedicineResponse created = medicineService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<MedicineResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MedicineRequest request) {
        return ResponseEntity.ok(medicineService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        medicineService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/batches")
    public ResponseEntity<List<MedicineBatchResponse>> getBatches(
            @PathVariable Long id,
            @RequestParam(required = false) BatchStatus status) {
        return ResponseEntity.ok(medicineBatchService.findByMedicineId(id, status));
    }

    @PostMapping("/{id}/batches")
    public ResponseEntity<MedicineBatchResponse> createBatch(
            @PathVariable Long id,
            @Valid @RequestBody MedicineBatchRequest request) {
        MedicineBatchResponse created = medicineBatchService.createBatch(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{batchId}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }
}
