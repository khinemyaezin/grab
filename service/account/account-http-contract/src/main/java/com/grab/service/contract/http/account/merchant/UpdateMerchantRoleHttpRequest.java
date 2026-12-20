package com.grab.service.contract.http.account.merchant;

import java.util.Set;

public record UpdateMerchantRoleHttpRequest(
        String name,
        String description,
        boolean active,
        Set<String> authorityCodes,
        String scopeKey,
        String scopeId
) {
}
