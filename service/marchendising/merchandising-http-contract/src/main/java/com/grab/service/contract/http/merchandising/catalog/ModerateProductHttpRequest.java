package com.grab.service.contract.http.merchandising.catalog;

public record ModerateProductHttpRequest(
        String merchantId,
        String action,
        String reason,
        String targetStatus
) {
}
