package com.grab.service.contract.http.account.merchant;

public record BusinessMerchantApplicationHttpResponse(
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
) {}
