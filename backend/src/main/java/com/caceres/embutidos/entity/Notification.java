package com.caceres.embutidos.entity;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import jakarta.persistence.Index;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "notifications",
        indexes = {
                @Index(name = "idx_notification_inbox", columnList = "recipient_id,id"),
                @Index(name = "idx_notification_event", columnList = "deduplication_key")
        },
        uniqueConstraints = @UniqueConstraint(
                name = "uk_notification_recipient_deduplication",
                columnNames = {"recipient_id", "deduplication_key"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @NotBlank
    @Column(nullable = false, length = 300)
    private String message;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_flag", nullable = false)
    private boolean read;

    // Null on historical rows: read rows are implicitly seen.
    @Column(name = "seen_flag")
    private Boolean seen;

    private Long productId;

    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    public boolean wasSeen() {
        return read || Boolean.TRUE.equals(seen);
    }

    @Column(length = 120)
    private String targetPath;

    @NotBlank
    @Column(name = "deduplication_key", nullable = false, length = 180)
    private String deduplicationKey;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;
}
