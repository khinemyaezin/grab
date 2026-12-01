package com.grab.service.contract.http.account.identity;

public record UserRegistrationHttpResponse(
        String id,
        String email,
        String status,
        String createdAt
) {}
