package com.grab.service.contract.http.account.customer;

import java.time.Instant;

public record CustomerHttpResponse(
        String id,
        String userId,
        String email,
        String displayName,
        String status,
        Instant createdAt,
        Instant updatedAt
) {}
