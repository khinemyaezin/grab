package com.merchant.domain.policy;

import com.grab.framework.id.Id;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;

import java.util.Locale;
import java.util.Objects;

public final class StorefrontMediaPolicy {

    public StorefrontMediaType parseMediaType(String value) {
        if (value == null || value.isBlank()) {
            throw invalidMedia("mediaType is required");
        }
        try {
            return StorefrontMediaType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalidMedia("Unsupported mediaType: " + value);
        }
    }

    public void requireValidUpload(
            StorefrontMediaType mediaType,
            String filename,
            String contentType,
            Long sizeBytes
    ) {
        Objects.requireNonNull(mediaType, "mediaType is required");
        if (filename == null || filename.isBlank()) {
            throw invalidMedia("filename is required");
        }
        if (contentType == null || contentType.isBlank()) {
            throw invalidMedia("contentType is required");
        }
        String normalizedContentType = contentType.trim().toLowerCase(Locale.ROOT);
        if (!mediaType.allowedContentTypes().contains(normalizedContentType)) {
            throw invalidMedia("contentType is not allowed");
        }
        if (sizeBytes == null || sizeBytes <= 0L) {
            throw invalidMedia("sizeBytes must be greater than zero");
        }
        if (sizeBytes > mediaType.maxSizeBytes()) {
            throw invalidMedia("file exceeds max size");
        }
    }

    public void requireOwnedMediaKey(
            StorefrontMediaKey key,
            Id merchantId,
            Id storefrontId,
            StorefrontMediaType mediaType
    ) {
        Objects.requireNonNull(key, "key is required");
        if (!key.isOwnedBy(merchantId, storefrontId, mediaType)) {
            throw invalidMedia("storageKey does not belong to this storefront media slot");
        }
    }

    public void requireObjectUploaded(StorefrontMediaKey key, boolean exists) {
        if (!exists) {
            throw invalidMedia("uploaded media object was not found: " + key.value());
        }
    }

    public String sanitizedExtension(String filename, String contentType) {
        if (filename != null) {
            int dot = filename.lastIndexOf('.');
            if (dot >= 0 && dot < filename.length() - 1) {
                String cleaned = filename.substring(dot)
                        .toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9.]", "");
                if (cleaned.equals(".jpg") || cleaned.equals(".jpeg") || cleaned.equals(".png") || cleaned.equals(".webp")) {
                    return cleaned;
                }
            }
        }
        if (contentType == null) {
            return "";
        }
        return switch (contentType.trim().toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };
    }

    private MerchantDomainException invalidMedia(String detail) {
        return new MerchantDomainException(new MerchantDomainError.InvalidStorefrontMedia(detail), detail);
    }
}
