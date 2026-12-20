package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.AssertTrue;

public record AcceptMerchantInvitationRequest(
        String invitationId,
        String acceptanceToken
) {
    @AssertTrue(message = "Either invitationId or acceptanceToken is required")
    public boolean hasTarget() {
        boolean hasId = invitationId != null && !invitationId.isBlank();
        boolean hasToken = acceptanceToken != null && !acceptanceToken.isBlank();
        return hasId || hasToken;
    }
}
