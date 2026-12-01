package com.grab.service.contract.http.account.identity;

public record SwitchContextHttpRequest(
        String userId,
        String targetAssignmentId,
        String currentRefreshToken
) {}
