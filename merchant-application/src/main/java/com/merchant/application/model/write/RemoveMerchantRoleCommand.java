package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record RemoveMerchantRoleCommand(
        Id merchantId,
        String roleCode,
        String scopeKey,
        String scopeId
) implements Command<Void> {
    public RemoveMerchantRoleCommand {
        scopeKey = scopeKey == null || scopeKey.isBlank() ? null : scopeKey.trim();
        scopeId = scopeId == null || scopeId.isBlank() ? null : scopeId.trim();
    }
}

