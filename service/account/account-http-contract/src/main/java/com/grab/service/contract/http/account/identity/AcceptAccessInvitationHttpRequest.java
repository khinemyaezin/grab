package com.grab.service.contract.http.account.identity;

public record AcceptAccessInvitationHttpRequest(
        String invitationId,
        String acceptanceToken,
        String expectedScopeKey,
        String expectedScopeId
) {
}
