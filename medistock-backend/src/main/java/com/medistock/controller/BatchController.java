package com.medistock.controller;

import com.medistock.dto.MedicineBatchResponse;
import com.medistock.dto.MedicineResponse;
import com.medistock.service.MedicineBatchService;
import com.medistock.service.MedicineService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/batches")
@RequiredArgsConstructor
public class BatchController {

    private final MedicineService medicineService;
    private final MedicineBatchService medicineBatchService;

    @GetMapping("/low-stock")
    public ResponseEntity<List<MedicineResponse>> getLowStock() {
        return ResponseEntity.ok(medicineService.findLowStock());
    }

    @GetMapping("/expiring")
    public ResponseEntity<List<MedicineBatchResponse>> getExpiring(
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(medicineBatchService.findExpiring(days));
    }

    @GetMapping("/expired")
    public ResponseEntity<List<MedicineBatchResponse>> getExpired() {
        return ResponseEntity.ok(medicineBatchService.findExpired());
    }
}
