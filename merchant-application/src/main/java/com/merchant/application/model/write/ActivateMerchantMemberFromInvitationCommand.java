package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.time.Instant;
import java.util.Objects;

public record ActivateMerchantMemberFromInvitationCommand(
        Id merchantId,
        Id userId,
        String roleCode,
        Id invitedBy,
        Instant acceptedAt
) implements Command<MerchantMemberResult> {
    public ActivateMerchantMemberFromInvitationCommand {
        Objects.requireNonNull(merchantId, "merchantId is required");
        Objects.requireNonNull(userId, "userId is required");
        Objects.requireNonNull(roleCode, "roleCode is required");
    }
}
