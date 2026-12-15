package com.merchant.application.service;

import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.read.MerchantInvitationView;
import com.merchant.application.model.write.MerchantInvitationResult;
import com.merchant.application.port.inbound.ListMyPendingInvitationsUseCase;
import com.merchant.application.port.outbound.MerchantMemberQueryPort;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class ListMyPendingInvitationsService implements ListMyPendingInvitationsUseCase {
    private final MerchantMemberQueryPort queryPort;

    @Override
    public List<MerchantInvitationResult> execute(ListMyPendingInvitationsQuery query) {
        String userId = query.userId().getValue();
        Instant now = Instant.now();
        List<MerchantInvitationView> views = queryPort.findPendingInvitationsByUserId(userId, now);
        return views.stream()
                .map(MerchantInvitationResult::from)
                .toList();
    }
}
