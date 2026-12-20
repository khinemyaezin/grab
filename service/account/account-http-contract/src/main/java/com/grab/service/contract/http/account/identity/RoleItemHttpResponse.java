package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record RoleItemHttpResponse(
        String code,
        String name,
        String description,
        String kind,
        boolean active,
        boolean assignable,
        Set<String> authorities
) {}
