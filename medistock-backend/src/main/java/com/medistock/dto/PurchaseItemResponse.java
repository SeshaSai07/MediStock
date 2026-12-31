package com.medistock.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseItemResponse {

    private Long id;
    private Long medicineId;
    private String medicineName;
    private Long batchId;
    private String batchNumber;
    private Integer quantity;
    private BigDecimal unitPurchasePrice;
    private BigDecimal sellingPrice;
    private LocalDate expiryDate;
    private BigDecimal subtotal;
}
