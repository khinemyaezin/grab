package com.merchant.application.model.read;

public record GetBusinessMerchantApplicationResult(
        String merchantId,
        String applicantUserId,
        String type,
        String status,
        String primaryMarketCountryCode,
        String legalName,
        String displayName,
        String contactEmail,
        String contactPhone,
        String registrationCountryCode,
        String registrationNumber,
        String lifecycleReason,
        boolean completedContactInfo,
        boolean completedBasicInfo,
        boolean completedBusinessRegistration
) {
}
