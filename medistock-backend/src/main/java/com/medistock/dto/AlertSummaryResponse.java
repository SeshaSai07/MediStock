package com.medistock.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertSummaryResponse {

    private long totalMedicines;
    private BigDecimal totalStockValue;
    private long lowStockCount;
    private long expiringSoonCount;
    private long expiredCount;
}
