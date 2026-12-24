package com.caceres.embutidos.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Transient;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@DynamicUpdate
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Digits(integer = 10, fraction = 2)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Min(0)
    @Column(nullable = false)
    private int stock;

    @Min(0)
    @Column(nullable = false)
    private int minimumStock;

    @Column(length = 2048)
    private String imageUrl;

    @Column(nullable = false)
    private boolean active = true;

    // Rotate the alert identity only while inventory is above the threshold.
    @Column(length = 36)
    private String stockCycle;

    @Transient
    private boolean previouslyAboveMinimum;

    @PostLoad
    private void rememberStock() {
        previouslyAboveMinimum = stock > minimumStock;
    }

    @PreUpdate
    @PrePersist
    private void trackRecovery() {
        if ((stock > minimumStock && !previouslyAboveMinimum) || (previouslyAboveMinimum && stockCycle == null)) {
            stockCycle = UUID.randomUUID().toString();
        }
        rememberStock();
    }
}
