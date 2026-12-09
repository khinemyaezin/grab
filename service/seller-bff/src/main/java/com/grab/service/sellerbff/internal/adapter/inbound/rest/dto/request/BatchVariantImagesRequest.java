package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BatchVariantImagesRequest(
        @NotNull List<String> mediaIds,
        String thumbnailMediaId
) {}
