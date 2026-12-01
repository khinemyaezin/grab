package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.identity.application.model.write.ReplaceAccessCommand;
import com.identity.application.model.write.RevokeSessionsByScopeCommand;
import com.merchant.application.port.outbound.IdentityAccessManagementPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Set;

@Component
public class IdentityAccessManagementAdapter implements IdentityAccessManagementPort {

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public IdentityAccessManagementAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            IdGenerator idGenerator) {
        this.commandBus = commandBus;
        this.idGenerator = idGenerator;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public void replaceAccess(ReplaceAccessRequest request) {
        Id userId = idGenerator.convertIdFrom(request.userId());
        ReplaceAccessCommand command = new ReplaceAccessCommand(
                userId,
                request.previousRoleCode(),
                request.roleCode(),
                request.scopeKey(),
                request.scopeId(),
                request.authorityCodes()
        );
        commandBus.dispatch(command);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public void revokeAccess(RevokeAccessRequest request) {
        Id userId = idGenerator.convertIdFrom(request.userId());
        ReplaceAccessCommand command = new ReplaceAccessCommand(
                userId,
                request.roleCode(),
                null,
                request.scopeKey(),
                request.scopeId(),
                Set.of()
        );
        commandBus.dispatch(command);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public void revokeSessionsByScope(String scopeKey, String scopeId) {
        commandBus.dispatch(new RevokeSessionsByScopeCommand(scopeKey, scopeId));
    }
}
