package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

public record ProductModerationResponse(
        String productId,
        String action,
        String oldStatus,
        String newStatus,
        String reason
) {}
