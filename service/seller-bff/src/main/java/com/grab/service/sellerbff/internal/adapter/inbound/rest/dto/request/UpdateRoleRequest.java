package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.Set;

public record UpdateRoleRequest(
        @NotBlank
        String name,

        String description,

        boolean active,

        @NotEmpty
        Set<@Pattern(regexp = "[A-Z][A-Z0-9_]*") String> authorityCodes
) {
}
