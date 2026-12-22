package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SaveCategoryRequest(
        @NotBlank(message = "Category name is required")
        String name,
        String parentId,
        Boolean active,
        Boolean listingAllowed,
        String listingRestriction
) {}
