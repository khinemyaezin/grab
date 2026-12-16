package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.Set;

public record RemoveMerchantMemberCommand(
        Id merchantId,
        Id memberId,
        Id actorId,
        Set<String> actorRoleCodes
) implements Command<MerchantMemberResult> {
    public RemoveMerchantMemberCommand {
        actorRoleCodes = actorRoleCodes == null ? Set.of() : Set.copyOf(actorRoleCodes);
    }
}
