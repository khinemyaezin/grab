package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StartMerchantApplicationRequest(
        String businessType,
        @NotBlank(message = "Display name is required")
        @Size(max = 255)
        String displayName,
        @NotBlank(message = "Primary market country code is required")
        @Pattern(regexp = "\\s*[A-Za-z]{2}\\s*", message = "Country code must be a 2-letter ISO code")
        String primaryMarketCountryCode
) {}
