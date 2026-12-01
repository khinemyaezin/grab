package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record AuthenticatedActorHttpResponse(
        String platformUserId,
        String issuer,
        String subject,
        String email,
        Set<String> roles,
        Set<String> authorities,
        AccessContextInfo accessContext,
        long authenticationVersion
) {
    public record AccessContextInfo(
            String assignmentId,
            String scopeKey,
            String scopeId
    ) {}
}
