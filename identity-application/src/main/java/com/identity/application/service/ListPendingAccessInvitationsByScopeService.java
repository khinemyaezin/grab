package com.identity.application.service;

import com.identity.application.model.read.AccessInvitationView;
import com.identity.application.model.read.ListPendingAccessInvitationsByScopeQuery;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.port.inbound.ListPendingAccessInvitationsByScopeUseCase;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class ListPendingAccessInvitationsByScopeService implements ListPendingAccessInvitationsByScopeUseCase {
    private final AccessInvitationQueryPort queryPort;

    @Override
    public List<AccessInvitationResult> execute(ListPendingAccessInvitationsByScopeQuery query) {
        String scopeKey = query.scopeKey();
        String scopeId = query.scopeId();
        if (scopeKey == null || scopeKey.isBlank() || scopeId == null || scopeId.isBlank()) {
            return List.of();
        }
        Instant now = Instant.now();
        List<AccessInvitationView> views = queryPort.findPendingByScope(scopeKey.trim(), scopeId.trim(), now);
        return views.stream()
                .map(AccessInvitationResult::from)
                .toList();
    }
}
