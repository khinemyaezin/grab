package com.grab.service.contract.http.account.identity;

public record UserSummaryHttpResponse(
        String id,
        String email,
        String status,
        String createdAt
) {}
