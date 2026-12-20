package com.merchant.application.model.read;

import com.grab.framework.cqrs.query.Query;
import com.grab.framework.id.Id;
import com.merchant.application.model.write.MerchantInvitationResult;

import java.util.List;

public record ListMyPendingInvitationsQuery(
        Id userId,
        String userEmail
) implements Query<List<MerchantInvitationResult>> {
}
