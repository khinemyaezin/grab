package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.event.AccessInvitationChangedEvent;
import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class MerchantAccessInvitationListener {
    private static final Logger log = Loggers.getLogger(MerchantAccessInvitationListener.class);

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public MerchantAccessInvitationListener(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            IdGenerator idGenerator
    ) {
        this.commandBus = commandBus;
        this.idGenerator = idGenerator;
    }

    @EventListener
    public void onAccessInvitationChanged(AccessInvitationChangedEvent event) {
        if (event.currentStatus() != InvitationStatus.ACCEPTED) {
            return;
        }
        if (!MerchantScopeManifest.ACCOUNT_SCOPE_KEY.equalsIgnoreCase(event.scopeKey())) {
            return;
        }
        Id acceptedBy = event.acceptedBy();
        if (acceptedBy == null) {
            return;
        }
        String scopeId = event.scopeId();
        Id merchantId = idGenerator.convertIdFrom(scopeId);
        Instant acceptedAt = event.occurredAt() != null ? event.occurredAt() : Instant.now();
        log.info(
                "Activating merchant member from accepted invitationId={} merchantId={} userId={} role={}",
                event.invitationId().getValue(),
                scopeId,
                acceptedBy.getValue(),
                event.roleCode()
        );
        ActivateMerchantMemberFromInvitationCommand command = new ActivateMerchantMemberFromInvitationCommand(
                merchantId,
                acceptedBy,
                event.roleCode(),
                event.invitedBy(),
                acceptedAt
        );
        commandBus.dispatch(command);
    }
}
