package com.grab.service.contract.http.account.merchant;

public record FirstPartyApplicationHttpResponse(
        String merchantId,
        String applicantUserId,
        String type,
        String status,
        boolean completedContactInfo,
        boolean completedBasicInfo,
        boolean completedBusinessRegistration
) {}
