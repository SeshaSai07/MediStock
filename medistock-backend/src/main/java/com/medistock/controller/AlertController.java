package com.medistock.controller;

import com.medistock.dto.AlertSummaryResponse;
import com.medistock.dto.MedicineBatchResponse;
import com.medistock.dto.MedicineResponse;
import com.medistock.service.AlertService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/summary")
    public ResponseEntity<AlertSummaryResponse> getSummary() {
        return ResponseEntity.ok(alertService.getSummary());
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<MedicineResponse>> getLowStock() {
        return ResponseEntity.ok(alertService.getLowStock());
    }

    @GetMapping("/expiring")
    public ResponseEntity<List<MedicineBatchResponse>> getExpiring(
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(alertService.getExpiring(days));
    }

    @GetMapping("/expired")
    public ResponseEntity<List<MedicineBatchResponse>> getExpired() {
        return ResponseEntity.ok(alertService.getExpired());
    }

    @PostMapping("/run-expiry-check")
    public ResponseEntity<Map<String, Integer>> runExpiryCheck() {
        int count = alertService.runExpiryCheck();
        return ResponseEntity.ok(Map.of("newlyExpiredBatches", count));
    }
}
