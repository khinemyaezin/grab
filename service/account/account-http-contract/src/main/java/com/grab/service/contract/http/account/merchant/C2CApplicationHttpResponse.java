package com.grab.service.contract.http.account.merchant;

public record C2CApplicationHttpResponse(
        String merchantId,
        String applicantUserId,
        String type,
        String status,
        boolean completedContactInfo,
        boolean completedBasicInfo
) {}
