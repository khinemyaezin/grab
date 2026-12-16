package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.identity.AccessInvitationAcceptedIntegrationEvent;
import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;

@Component
public class MerchantAccessInvitationListener extends AbstractIntegrationEventListener {
    private static final Logger log = Loggers.getLogger(MerchantAccessInvitationListener.class);
    private static final String CONSUMER_NAME = "merchant.activate-member-from-invitation";

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public MerchantAccessInvitationListener(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            IdGenerator idGenerator,
            @Qualifier("merchantTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("merchantProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
        this.idGenerator = idGenerator;
    }

    @EventListener
    public void onAccessInvitationAccepted(AccessInvitationAcceptedIntegrationEvent event) {
        if (event == null) {
            return;
        }
        if (!MerchantScopeManifest.ACCOUNT_SCOPE_KEY.equalsIgnoreCase(event.scopeKey())) {
            return;
        }
        if (event.acceptedBy() == null || event.acceptedBy().isBlank()
                || event.scopeId() == null || event.scopeId().isBlank()) {
            return;
        }
        processDelivery(CONSUMER_NAME, () -> {
            Id acceptedBy = idGenerator.convertIdFrom(event.acceptedBy());
            Id merchantId = idGenerator.convertIdFrom(event.scopeId());
            Id invitedBy = event.invitedBy() == null || event.invitedBy().isBlank()
                    ? null
                    : idGenerator.convertIdFrom(event.invitedBy());
            Instant acceptedAt = event.occurredAt() != null ? event.occurredAt() : Instant.now();
            log.info(
                    "Activating merchant member from accepted invitationId={} merchantId={} userId={} role={}",
                    event.invitationId(),
                    event.scopeId(),
                    event.acceptedBy(),
                    event.roleCode()
            );
            ActivateMerchantMemberFromInvitationCommand command = new ActivateMerchantMemberFromInvitationCommand(
                    merchantId,
                    acceptedBy,
                    event.roleCode(),
                    invitedBy,
                    acceptedAt
            );
            commandBus.dispatch(command);
        });
    }
}
