package com.identity.application.port.inbound;

import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.write.AccessInvitationResult;

import java.util.List;

public interface ListPendingAccessInvitationsByEmailUseCase {
    List<AccessInvitationResult> execute(ListPendingAccessInvitationsByEmailQuery query);
}
