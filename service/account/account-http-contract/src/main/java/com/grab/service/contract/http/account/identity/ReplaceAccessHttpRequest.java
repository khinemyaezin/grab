package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record ReplaceAccessHttpRequest(
        String userId,
        String previousRoleCode,
        String replacementRoleCode,
        String scopeKey,
        String scopeId,
        Set<String> authorityCodes
) {}
