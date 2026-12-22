package com.inventory.application.model.write;

public record HomeDispatchResult(
        String locationId,
        String code,
        String name,
        boolean active,
        boolean routedToChannel
) {
}
