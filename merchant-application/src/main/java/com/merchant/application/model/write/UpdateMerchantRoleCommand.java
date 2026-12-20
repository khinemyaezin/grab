package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.Set;

public record UpdateMerchantRoleCommand(
        Id merchantId,
        String roleCode,
        String name,
        String description,
        boolean active,
        Set<String> authorityCodes,
        Set<String> actorAuthorities,
        String scopeKey,
        String scopeId
) implements Command<MerchantRoleResult> {
    public UpdateMerchantRoleCommand {
        authorityCodes = authorityCodes == null ? Set.of() : Set.copyOf(authorityCodes);
        actorAuthorities = actorAuthorities == null ? Set.of() : Set.copyOf(actorAuthorities);
        scopeKey = scopeKey == null || scopeKey.isBlank() ? null : scopeKey.trim();
        scopeId = scopeId == null || scopeId.isBlank() ? null : scopeId.trim();
    }
}
