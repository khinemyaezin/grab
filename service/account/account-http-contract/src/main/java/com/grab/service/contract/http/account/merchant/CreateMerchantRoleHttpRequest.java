package com.grab.service.contract.http.account.merchant;

import java.util.Set;

public record CreateMerchantRoleHttpRequest(
        String roleCode,
        String name,
        String description,
        Set<String> authorityCodes,
        String scopeKey,
        String scopeId
) {
}
