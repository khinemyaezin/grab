package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record AuthTokensHttpResponse(
        String accessToken,
        String refreshToken,
        long expiresInMs,
        String userId,
        String email,
        Set<String> roles,
        String status,
        boolean contextSelectionRequired
) {}
