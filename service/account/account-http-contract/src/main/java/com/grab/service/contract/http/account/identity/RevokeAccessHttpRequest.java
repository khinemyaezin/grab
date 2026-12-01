package com.grab.service.contract.http.account.identity;

public record RevokeAccessHttpRequest(
        String userId,
        String roleCode,
        String scopeKey,
        String scopeId
) {}
