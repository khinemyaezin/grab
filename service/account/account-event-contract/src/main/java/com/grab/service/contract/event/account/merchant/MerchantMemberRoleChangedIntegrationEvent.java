package com.grab.service.contract.event.account.merchant;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record MerchantMemberRoleChangedIntegrationEvent(
        String memberId,
        String merchantId,
        String userId,
        String previousRole,
        String newRole,
        Instant occurredAt,
        int version
) implements Event {
}
