package com.grab.service.contract.event.account.merchant;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record MerchantMemberRemovedIntegrationEvent(
        String memberId,
        String merchantId,
        String userId,
        String role,
        Instant occurredAt,
        int version
) implements Event {
}
