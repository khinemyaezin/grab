package com.merchant.application.port.inbound;

import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;

public interface ActivateMerchantMemberFromInvitationUseCase {
    MerchantMemberResult execute(ActivateMerchantMemberFromInvitationCommand command);
}
