package com.merchant.application.port.outbound;

import com.merchant.domain.valueobject.StorefrontMediaKey;

import java.time.Instant;
import java.util.Map;

public interface StorefrontMediaStoragePort {

    PresignedMediaUpload createPresignedUpload(StorefrontMediaKey key, String contentType, long sizeBytes);

    boolean objectExists(StorefrontMediaKey key);

    String resolvePublicUrl(StorefrontMediaKey key);

    void deleteBestEffort(StorefrontMediaKey key);

    record PresignedMediaUpload(
            String url,
            String method,
            Map<String, String> requiredHeaders,
            String storageKey,
            Instant expiresAt
    ) {
        public PresignedMediaUpload {
            requiredHeaders = requiredHeaders == null ? Map.of() : Map.copyOf(requiredHeaders);
        }
    }
}
