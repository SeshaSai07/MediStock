package com.medistock.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class MedicineBatchRequest {

    @NotBlank(message = "Batch number is required")
    @Size(max = 60, message = "Batch number must not exceed 60 characters")
    private String batchNumber;

    @NotNull(message = "Quantity available is required")
    @Min(value = 0, message = "Quantity available must be 0 or greater")
    private Integer quantityAvailable;

    private LocalDate manufacturingDate;

    @NotNull(message = "Expiry date is required")
    private LocalDate expiryDate;

    @NotNull(message = "Purchase price is required")
    @DecimalMin(value = "0.00", message = "Purchase price must be 0.00 or greater")
    @Digits(integer = 8, fraction = 2, message = "Purchase price must have at most 8 integer digits and 2 decimal places")
    private BigDecimal purchasePrice;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.01", message = "Selling price must be at least 0.01")
    @Digits(integer = 8, fraction = 2, message = "Selling price must have at most 8 integer digits and 2 decimal places")
    private BigDecimal sellingPrice;
}
