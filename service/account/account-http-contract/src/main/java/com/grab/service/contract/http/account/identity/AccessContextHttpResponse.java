package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record AccessContextHttpResponse(
        String assignmentId,
        Set<String> roleCodes,
        String scopeKey,
        String scopeId,
        String expiresAt,
        String title,
        String subtitle
) {}
