package com.medistock.dto;

import com.medistock.entity.BatchStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MedicineBatchResponse {

    private Long id;
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private Integer quantityAvailable;
    private LocalDate manufacturingDate;
    private LocalDate expiryDate;
    private BigDecimal purchasePrice;
    private BigDecimal sellingPrice;
    private BatchStatus status;
    private long daysUntilExpiry;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
