package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateProductMediaUploadRequest(
        @NotBlank String filename,
        @NotBlank String contentType,
        @NotNull @Min(1) Long sizeBytes
) {}
