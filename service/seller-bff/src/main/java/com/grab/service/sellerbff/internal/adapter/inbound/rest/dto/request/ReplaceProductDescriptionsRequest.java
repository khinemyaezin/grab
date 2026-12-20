package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReplaceProductDescriptionsRequest(
        @NotNull @Valid List<Description> descriptions
) {
    public record Description(
            String id,
            @NotBlank String name,
            String title,
            @NotBlank String description
    ) {}
}
