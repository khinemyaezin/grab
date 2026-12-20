package com.grab.service.contract.http.account.identity;

public record RevokeSessionsByScopeHttpRequest(
        String scopeKey,
        String scopeId
) {}
