package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import com.identity.application.model.write.UpdateScopeDisplayCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;

@Component
public class InventoryScopeDisplayProjectionListener extends AbstractIntegrationEventListener {
    private static final String CONSUMER = "identity.project-inventory-scope-display";
    private static final String FULFILLMENT_LOCATION_SCOPE = "inventory.fulfillment-location";

    private final CommandBus commandBus;
    private final IdGenerator ids;

    public InventoryScopeDisplayProjectionListener(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            IdGenerator ids,
            @Qualifier("identityTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("identityProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
        this.ids = ids;
    }

    @EventListener
    public void onLocationDisplayChanged(LocationDisplayChangedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            String locationId = event.locationId();
            String name = event.name();
            if (locationId == null || locationId.isBlank()) {
                return;
            }
            if (name == null || name.isBlank()) {
                return;
            }
            Id scopeId = ids.convertIdFrom(locationId);
            String code = event.code();
            Instant occurredAt = event.occurredAt();
            Long sourceRevision = occurredAt == null ? null : occurredAt.toEpochMilli();
            UpdateScopeDisplayCommand command = new UpdateScopeDisplayCommand(
                    FULFILLMENT_LOCATION_SCOPE,
                    scopeId,
                    name,
                    code,
                    sourceRevision
            );
            commandBus.dispatch(command);
        });
    }
}
