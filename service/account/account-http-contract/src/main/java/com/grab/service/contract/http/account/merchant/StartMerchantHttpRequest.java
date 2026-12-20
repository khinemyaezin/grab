package com.grab.service.contract.http.account.merchant;

public record StartMerchantHttpRequest(
        String applicantUserId,
        String businessType,
        String displayName,
        String primaryMarketCountryCode
) {}
