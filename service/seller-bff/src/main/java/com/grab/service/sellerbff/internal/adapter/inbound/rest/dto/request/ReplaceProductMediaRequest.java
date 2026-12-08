package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReplaceProductMediaRequest(
        @NotNull @Valid List<Media> medias
) {
    public record Media(
            String id,
            @NotBlank String storageKey,
            String contentType,
            Integer rank
    ) {}
}
