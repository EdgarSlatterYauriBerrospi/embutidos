package com.caceres.embutidos.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.caceres.embutidos.entity.PaymentMethod;
import com.caceres.embutidos.entity.SaleStatus;

public record SaleResponse(
        Long id,
        Instant saleDate,
        BigDecimal total,
        PaymentMethod paymentMethod,
        String paymentReference,
        Long userId,
        String registeredByName,
        List<SaleLineResponse> lines,
        SaleStatus status,
        Instant cancellationDate,
        String cancellationReason,
        Long cancelledByUserId
) {
}
