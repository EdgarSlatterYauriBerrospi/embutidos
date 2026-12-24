package com.caceres.embutidos.dto;

import java.time.Instant;

import com.caceres.embutidos.entity.NotificationType;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String message,
        Instant createdAt,
        boolean read,
        String targetPath,
        boolean seen,
        java.math.BigDecimal amount,
        String imageUrl
) {
}
