package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record MerchantHttpResponse(
        String merchantId,
        String businessType,
        String status,
        String legalName,
        String displayName,
        Instant createdAt,
        Instant updatedAt
) {}
