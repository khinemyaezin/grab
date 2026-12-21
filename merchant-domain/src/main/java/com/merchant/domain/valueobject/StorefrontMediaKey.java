package com.merchant.domain.valueobject;

import com.grab.framework.id.Id;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Objects;

public record StorefrontMediaKey(String value) {
    public static final int MAX_LENGTH = 512;

    public StorefrontMediaKey {
        if (value == null || value.isBlank()) {
            throw invalidKey("storageKey is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_LENGTH) {
            throw invalidKey("storageKey must not exceed " + MAX_LENGTH + " characters");
        }
        if (containsPathTraversal(trimmed)) {
            throw invalidKey("storageKey must not contain path traversal");
        }
        value = trimmed;
    }

    public static StorefrontMediaKey forAsset(
            Id merchantId,
            Id storefrontId,
            StorefrontMediaType mediaType,
            Id objectId,
            String extension
    ) {
        Objects.requireNonNull(merchantId, "merchantId is required");
        Objects.requireNonNull(storefrontId, "storefrontId is required");
        Objects.requireNonNull(mediaType, "mediaType is required");
        Objects.requireNonNull(objectId, "objectId is required");
        String safeExtension = extension == null ? "" : extension;
        String path = "merchants/%s/storefronts/%s/%s/%s%s".formatted(
                merchantId.getValue(),
                storefrontId.getValue(),
                mediaType.pathSegment(),
                objectId.getValue(),
                safeExtension
        );
        return new StorefrontMediaKey(path);
    }

    public boolean isOwnedBy(Id merchantId, Id storefrontId, StorefrontMediaType mediaType) {
        if (merchantId == null || storefrontId == null || mediaType == null) {
            return false;
        }
        if (merchantId.getValue() == null || storefrontId.getValue() == null) {
            return false;
        }
        String prefix = "merchants/%s/storefronts/%s/%s/".formatted(
                merchantId.getValue(),
                storefrontId.getValue(),
                mediaType.pathSegment()
        );
        return value.startsWith(prefix) && value.length() > prefix.length();
    }

    private static boolean containsPathTraversal(String key) {
        for (String part : key.split("/")) {
            if ("..".equals(part)) {
                return true;
            }
        }
        return false;
    }

    private static MerchantDomainException invalidKey(String detail) {
        return new MerchantDomainException(new MerchantDomainError.InvalidStorefrontMedia(detail), detail);
    }
}
