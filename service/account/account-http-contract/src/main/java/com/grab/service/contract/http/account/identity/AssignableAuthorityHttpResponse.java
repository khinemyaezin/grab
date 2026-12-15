package com.grab.service.contract.http.account.identity;

public record AssignableAuthorityHttpResponse(
        String code,
        String moduleKey,
        String name,
        String description
) {
}
