package com.caceres.embutidos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import com.caceres.embutidos.entity.PurchasePresentation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Quantity and cost refer to the selected presentation. Legacy requests use individual units. */
public record PurchaseLineRequest(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(Integer.MAX_VALUE) @Digits(integer = 10, fraction = 0) BigDecimal quantity,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal unitCost,
        @NotNull LocalDate entryDate,
        @NotNull LocalDate expirationDate,
        PurchasePresentation presentation,
        @Min(1) @Max(Integer.MAX_VALUE) @Digits(integer = 10, fraction = 0) BigDecimal unitsPerPackage
) {
    public PurchaseLineRequest {
        if (presentation == null) presentation = PurchasePresentation.UNIT;
        if (presentation == PurchasePresentation.UNIT && unitsPerPackage == null) unitsPerPackage = BigDecimal.ONE;
    }
}
