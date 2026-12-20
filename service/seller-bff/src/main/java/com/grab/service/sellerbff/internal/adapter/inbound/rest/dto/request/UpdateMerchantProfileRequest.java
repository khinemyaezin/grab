package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateMerchantProfileRequest(
        @NotBlank @Size(max = 255)
        String legalName,
        @Size(max = 255)
        String displayName,
        @Pattern(regexp = "^(\\s*[A-Za-z]{2}\\s*)?$", message = "Registration country code must be a 2-letter ISO code")
        String registrationCountryCode,
        @Size(max = 255)
        String registrationNumber,
        @NotBlank @Email @Size(max = 255)
        String contactEmail,
        @NotBlank @Size(max = 64)
        String contactPhone,
        @Size(max = 255)
        String addressLine1,
        @Size(max = 255)
        String addressLine2,
        @Size(max = 128)
        String addressCity,
        @Size(max = 128)
        String addressRegion,
        @Size(max = 32)
        String addressPostalCode,
        @Pattern(regexp = "^(\\s*[A-Za-z]{2}\\s*)?$", message = "Address country code must be a 2-letter ISO code")
        String addressCountryCode
) {}
