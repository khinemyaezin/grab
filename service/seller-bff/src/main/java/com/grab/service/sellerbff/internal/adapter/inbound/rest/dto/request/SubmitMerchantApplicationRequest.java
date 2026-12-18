package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SubmitMerchantApplicationRequest(
        @NotBlank(message = "applicationId is required")
        String applicationId
) {}
