package com.grab.service.contract.http.account.merchant;

public record UpdateMerchantProfileHttpRequest(
        String merchantId,
        String applicantUserId,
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
        String addressCountryCode
) {}
