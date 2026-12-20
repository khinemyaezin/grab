package com.identity.application.model.read;

import java.util.Set;

public record ListRolesResult(
        String code,
        String name,
        String description,
        String kind,
        boolean active,
        boolean assignable,
        Set<String> authorities,
        String scopeKey,
        String scopeId
) {
}
