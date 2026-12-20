package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record InviteMemberRequest(
        String targetUserId,
        @Email(message = "Valid email address is required")
        String email,
        @NotBlank(message = "Role is required")
        String role,
        Instant expiresAt
) {
    public InviteMemberRequest(String targetUserId, String role, Instant expiresAt) {
        this(targetUserId, null, role, expiresAt);
    }

    @AssertTrue(message = "Either email or targetUserId is required")
    public boolean hasTarget() {
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasUserId = targetUserId != null && !targetUserId.isBlank();
        return hasEmail || hasUserId;
    }
}
