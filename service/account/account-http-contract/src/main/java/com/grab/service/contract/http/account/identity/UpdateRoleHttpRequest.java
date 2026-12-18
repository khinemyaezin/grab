package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record UpdateRoleHttpRequest(
        String name,
        String description,
        boolean active,
        Set<String> authorityCodes
) {
}

