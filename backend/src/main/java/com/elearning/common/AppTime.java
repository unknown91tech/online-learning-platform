package com.elearning.common;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** The platform runs for SRH Heidelberg, so calendar dates are interpreted in German time. */
public final class AppTime {

    public static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private AppTime() {
    }

    public static LocalDate toDate(Instant instant) {
        return instant.atZone(ZONE).toLocalDate();
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }
}
