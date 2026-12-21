package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateStorefrontMediaUploadRequest(
        @NotBlank(message = "mediaType is required")
        String mediaType,
        @NotBlank(message = "filename is required")
        String filename,
        @NotBlank(message = "contentType is required")
        String contentType,
        @NotNull(message = "sizeBytes is required")
        @Positive(message = "sizeBytes must be greater than zero")
        Long sizeBytes
) {}
