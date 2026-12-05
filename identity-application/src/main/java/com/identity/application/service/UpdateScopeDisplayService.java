package com.identity.application.service;

import com.grab.framework.id.Id;
import com.identity.application.model.write.UpdateScopeDisplayCommand;
import com.identity.application.port.inbound.UpdateScopeDisplayUseCase;
import com.identity.application.port.outbound.ScopeDisplayViewRepository;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UpdateScopeDisplayService implements UpdateScopeDisplayUseCase {
    private final ScopeDisplayViewRepository displays;

    @Override
    public void execute(UpdateScopeDisplayCommand command) {
        String rawScopeKey = command.scopeKey();
        Id scopeId = command.scopeId();
        String rawTitle = command.title();
        if (rawScopeKey == null || rawScopeKey.isBlank()) {
            return;
        }
        if (scopeId == null) {
            return;
        }
        String scopeIdValue = scopeId.getValue();
        if (scopeIdValue == null || scopeIdValue.isBlank()) {
            return;
        }
        if (rawTitle == null || rawTitle.isBlank()) {
            return;
        }
        String scopeKey = rawScopeKey.trim();
        String title = rawTitle.trim();
        String rawSubtitle = command.subtitle();
        String subtitle = rawSubtitle == null || rawSubtitle.isBlank() ? null : rawSubtitle.trim();
        Long sourceRevision = command.sourceRevision();
        displays.update(scopeKey, scopeId, title, subtitle, sourceRevision);
    }
}
