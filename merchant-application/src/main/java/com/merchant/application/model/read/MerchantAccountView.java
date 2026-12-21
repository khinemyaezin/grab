package com.merchant.application.model.read;

import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;

import java.time.Instant;

public record MerchantAccountView(
        String merchantId,
        String applicantUserId,
        MerchantType type,
        String primaryMarketCountryCode,
        String legalName,
        String displayName,
        String registrationCountryCode,
        String registrationNumber,
        String contactEmail,
        String contactPhone,
        String addressLine1,
        String addressLine2,
        String addressCity,
        String addressRegion,
        String addressPostalCode,
        String addressCountryCode,
        MerchantStatus status,
        String lifecycleReason,
        String reviewedBy,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt,
        long version
) {
    public boolean completedBasicInfo() {
        return isPresent(displayName) && isPresent(primaryMarketCountryCode);
    }

    public boolean completedContactInfo() {
        return isPresent(legalName) && isPresent(contactEmail) && isPresent(contactPhone);
    }

    public boolean completedBusinessRegistration() {
        return isPresent(registrationCountryCode) && isPresent(registrationNumber);
    }

    public boolean completedAddressInfo() {
        return isPresent(addressLine1)
                && isPresent(addressCity)
                && isPresent(addressPostalCode)
                && isPresent(addressCountryCode);
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
