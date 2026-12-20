package com.identity.application.service;

import com.identity.application.model.read.AccessInvitationView;
import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.port.inbound.ListPendingAccessInvitationsByEmailUseCase;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@RequiredArgsConstructor
public class ListPendingAccessInvitationsByEmailService implements ListPendingAccessInvitationsByEmailUseCase {
    private final AccessInvitationQueryPort queryPort;

    @Override
    public List<AccessInvitationResult> execute(ListPendingAccessInvitationsByEmailQuery query) {
        String rawEmail = query.inviteeEmail();
        if (rawEmail == null || rawEmail.isBlank()) {
            return List.of();
        }
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        List<AccessInvitationView> views = queryPort.findPendingByInviteeEmail(normalizedEmail, now);
        String scopeFilter = query.scopeKey();
        if (scopeFilter != null && !scopeFilter.isBlank()) {
            String normalizedScope = scopeFilter.trim();
            return views.stream()
                    .filter(view -> normalizedScope.equalsIgnoreCase(view.scopeKey()))
                    .map(AccessInvitationResult::from)
                    .toList();
        }
        return views.stream()
                .map(AccessInvitationResult::from)
                .toList();
    }
}
