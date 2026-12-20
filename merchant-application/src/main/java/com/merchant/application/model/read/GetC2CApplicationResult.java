package com.merchant.application.model.read;

public record GetC2CApplicationResult(
        String merchantId,
        String applicantUserId,
        String type,
        String status,
        String primaryMarketCountryCode,
        String legalName,
        String displayName,
        String contactEmail,
        String contactPhone,
        String addressLine1,
        String addressLine2,
        String addressCity,
        String addressRegion,
        String addressPostalCode,
        String addressCountryCode,
        String lifecycleReason,
        boolean completedContactInfo,
        boolean completedBasicInfo,
        boolean completedAddressInfo
) {
}
