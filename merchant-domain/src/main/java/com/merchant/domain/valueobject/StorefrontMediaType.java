package com.merchant.domain.valueobject;

import java.util.Set;

public enum StorefrontMediaType {
    LOGO("logo", 2L * 1024L * 1024L),
    BANNER("banner", 5L * 1024L * 1024L);

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final String pathSegment;
    private final long maxSizeBytes;

    StorefrontMediaType(String pathSegment, long maxSizeBytes) {
        this.pathSegment = pathSegment;
        this.maxSizeBytes = maxSizeBytes;
    }

    public String pathSegment() {
        return pathSegment;
    }

    public long maxSizeBytes() {
        return maxSizeBytes;
    }

    public Set<String> allowedContentTypes() {
        return ALLOWED_CONTENT_TYPES;
    }
}
