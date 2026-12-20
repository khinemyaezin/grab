package com.grab.service.contract.http.account.identity;

public record SellerRegistrationHttpResponse(
        String status,
        String id,
        String email,
        String userStatus,
        String createdAt
) {}
