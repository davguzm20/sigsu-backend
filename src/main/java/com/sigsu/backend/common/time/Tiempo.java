package com.sigsu.backend.common.time;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

public final class Tiempo {

    public static final ZoneId LIMA = ZoneId.of("America/Lima");
    public static final ZoneOffset UTC = ZoneOffset.UTC;

    private Tiempo() {
    }

    public static LocalDateTime ahoraUtc() {
        return LocalDateTime.ofInstant(Instant.now(Clock.systemUTC()), UTC);
    }

    public static LocalDate hoyLima() {
        return LocalDate.now(LIMA);
    }

    public static OffsetDateTime aLima(LocalDateTime utc) {
        if (utc == null) {
            return null;
        }
        return utc.atZone(UTC).withZoneSameInstant(LIMA).toOffsetDateTime();
    }

    public static LocalDateTime aUtc(LocalDateTime lima) {
        if (lima == null) {
            return null;
        }
        return lima.atZone(LIMA).withZoneSameInstant(UTC).toLocalDateTime();
    }
}
