package com.caceres.embutidos.dto;

import com.caceres.embutidos.entity.PurchasePresentation;
import java.time.LocalDate;
import java.math.BigDecimal;

public record PurchaseLineResponse(
        Long id,
        Long productId,
        int quantity,
        BigDecimal unitCost,
        BigDecimal subtotal,
        PurchasePresentation presentation,
        int presentationQuantity,
        int unitsPerPackage,
        BigDecimal presentationCost,
        LocalDate entryDate,
        LocalDate expirationDate
) {
}
