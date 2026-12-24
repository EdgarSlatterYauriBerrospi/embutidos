package com.caceres.embutidos.config;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BusinessTimeTest {
    @Test
    void separatesLimaMidnightFromUtcStorageAndHostClock() {
        Instant now = Instant.parse("2027-01-01T04:59:59Z");
        Clock clock = Clock.fixed(now, ZoneId.of("Asia/Tokyo"));
        BusinessTime time = new BusinessTime(clock, ZoneOffset.UTC);
        assertEquals(LocalDate.of(2026, 12, 31), time.today());
        assertEquals(time.today(), time.businessDate(time.timestamp()));
        assertEquals(now, time.instant(time.timestamp()));
        assertEquals("31/12/2026 11:59 PM", time.display(time.timestamp()));
        assertEquals("01/01/2027 12:00 AM", time.display(time.timestamp().plusSeconds(1)));

        BusinessTime legacy = new BusinessTime(clock, ZoneId.of("America/Lima"));
        assertEquals(now, legacy.instant(LocalDateTime.parse("2026-12-31T23:59:59")));
        assertEquals(legacy.today().atStartOfDay(), legacy.startOfDay(legacy.today()));
    }
}
