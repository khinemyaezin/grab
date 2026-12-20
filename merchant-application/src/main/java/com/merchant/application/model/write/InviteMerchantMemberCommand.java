package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;
import com.merchant.domain.valueobject.MerchantRole;

import java.time.Instant;
import java.util.Set;

public record InviteMerchantMemberCommand(
        Id merchantId,
        Id actorId,
        Id targetUserId,
        String targetEmail,
        MerchantRole role,
        Instant expiresAt,
        Set<String> actorRoleCodes,
        String scopeKey,
        String scopeId
) implements Command<MerchantMemberResult> {
    public InviteMerchantMemberCommand {
        actorRoleCodes = actorRoleCodes == null ? Set.of() : Set.copyOf(actorRoleCodes);
        scopeKey = scopeKey == null || scopeKey.isBlank() ? null : scopeKey.trim();
        scopeId = scopeId == null || scopeId.isBlank() ? null : scopeId.trim();
    }
}
