package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.identity.application.model.write.RevokeSessionsByRoleCommand;
import com.identity.domain.event.RoleAuthorityChangedEvent;
import com.identity.domain.event.RoleStatusChangedEvent;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class RoleSessionRevocationEventListener {

    private final CommandBus commandBus;

    public RoleSessionRevocationEventListener(@Qualifier("accountCommandBus") CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    @EventListener
    public void onRoleAuthorityChanged(RoleAuthorityChangedEvent event) {
        if (event == null) {
            return;
        }
        String scopeKey = event.scopeKey();
        String scopeId = event.scopeId();
        String roleCode = event.roleCode();
        revokeIfScoped(scopeKey, scopeId, roleCode);
    }

    @EventListener
    public void onRoleStatusChanged(RoleStatusChangedEvent event) {
        if (event == null || event.active()) {
            return;
        }
        String scopeKey = event.scopeKey();
        String scopeId = event.scopeId();
        String roleCode = event.roleCode();
        revokeIfScoped(scopeKey, scopeId, roleCode);
    }

    private void revokeIfScoped(String scopeKey, String scopeId, String roleCode) {
        if (scopeKey == null || scopeKey.isBlank()) {
            return;
        }
        if (scopeId == null || scopeId.isBlank()) {
            return;
        }
        if (roleCode == null || roleCode.isBlank()) {
            return;
        }
        RevokeSessionsByRoleCommand command = new RevokeSessionsByRoleCommand(scopeKey, scopeId, roleCode);
        commandBus.dispatch(command);
    }
}
