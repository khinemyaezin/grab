package com.merchant.application.port.inbound;

import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.write.MerchantInvitationResult;

import java.util.List;

public interface ListMyPendingInvitationsUseCase {
    List<MerchantInvitationResult> execute(ListMyPendingInvitationsQuery query);
}
