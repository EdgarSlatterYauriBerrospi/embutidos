package com.caceres.embutidos.config;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public final class BusinessTime {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter
            .ofPattern("dd/MM/yyyy hh:mm a", Locale.ENGLISH).withZone(LIMA);

    private final Clock clock;
    private final ZoneId storage;

    @Autowired
    public BusinessTime(@Value("${app.storage-zone}") String storageZone) {
        this(Clock.systemUTC(), ZoneId.of(storageZone));
    }

    BusinessTime(Clock clock, ZoneId storage) {
        this.clock = clock;
        this.storage = storage;
    }

    // MySQL DATETIME has no offset. Keep one convention for existing and new rows.
    public LocalDateTime timestamp() {
        return LocalDateTime.ofInstant(clock.instant(), storage).truncatedTo(ChronoUnit.MICROS);
    }

    public Instant instant(LocalDateTime stored) {
        return stored == null ? null : stored.atZone(storage).toInstant();
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(LIMA));
    }

    public LocalDate businessDate(LocalDateTime stored) {
        return instant(stored).atZone(LIMA).toLocalDate();
    }

    public LocalDateTime startOfDay(LocalDate date) {
        return LocalDateTime.ofInstant(date.atStartOfDay(LIMA).toInstant(), storage);
    }

    public String display(LocalDateTime stored) {
        return DISPLAY.format(instant(stored));
    }
}
