package com.caceres.embutidos.dto;

import java.time.Instant;

import com.caceres.embutidos.entity.StockMovementType;

public record StockMovementResponse(
        Long id,
        int quantity,
        Instant movementDate,
        String reason,
        StockMovementType type,
        Long productId,
        Long userId
) {
}
