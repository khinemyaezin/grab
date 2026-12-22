package com.catalog.domain.valueobject;

import java.util.Locale;

public enum ListingRestriction {
    OPEN,
    RESTRICTED;

    public static ListingRestriction defaultIfNull(ListingRestriction restriction) {
        return restriction == null ? OPEN : restriction;
    }

    public static ListingRestriction fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return OPEN;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("RESTRICTED".equals(normalized)) {
            return RESTRICTED;
        }
        return OPEN;
    }
}
