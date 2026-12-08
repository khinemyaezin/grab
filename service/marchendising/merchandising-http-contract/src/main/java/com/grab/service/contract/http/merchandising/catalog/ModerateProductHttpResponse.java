package com.grab.service.contract.http.merchandising.catalog;

public record ModerateProductHttpResponse(
        String productId,
        String action,
        String oldStatus,
        String newStatus,
        String reason
) {}
