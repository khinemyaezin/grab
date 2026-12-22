package com.inventory.application.model.read;

public record HomeDispatchReadinessResult(
        String locationId,
        String code,
        String name,
        boolean active,
        boolean routedToWebsite
) {
}
