package com.merchant.domain.valueobject;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Objects;

public record StorefrontMediaAsset(StorefrontMediaKey storageKey, String publicUrl) {
    public StorefrontMediaAsset {
        Objects.requireNonNull(storageKey, "storageKey is required");
        if (publicUrl == null || publicUrl.isBlank()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidStorefrontMedia("publicUrl is required"),
                    "publicUrl is required"
            );
        }
        publicUrl = publicUrl.trim();
    }
}
