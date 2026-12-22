package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

public record CategoryResponse(
        String id,
        String name,
        String parentId,
        boolean active,
        boolean listingAllowed,
        String listingRestriction
) {}
