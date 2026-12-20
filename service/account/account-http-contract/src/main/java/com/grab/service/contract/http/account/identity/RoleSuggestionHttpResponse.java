package com.grab.service.contract.http.account.identity;

public record RoleSuggestionHttpResponse(
        Long id,
        String name,
        String code
) {}
