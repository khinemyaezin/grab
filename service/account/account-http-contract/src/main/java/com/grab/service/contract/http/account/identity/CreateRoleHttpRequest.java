package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record CreateRoleHttpRequest(
        String roleCode,
        String name,
        String description,
        Set<String> authorityCodes
) {}
