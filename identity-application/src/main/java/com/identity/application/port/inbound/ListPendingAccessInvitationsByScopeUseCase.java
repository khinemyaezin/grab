package com.identity.application.port.inbound;

import com.identity.application.model.read.ListPendingAccessInvitationsByScopeQuery;
import com.identity.application.model.write.AccessInvitationResult;

import java.util.List;

public interface ListPendingAccessInvitationsByScopeUseCase {
    List<AccessInvitationResult> execute(ListPendingAccessInvitationsByScopeQuery query);
}
