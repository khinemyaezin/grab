package com.grab.service.merchandising.catalog.internal.adapter.inbound.event;

import com.catalog.application.model.write.UpsertMerchantAvailabilityCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantClosedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantReactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSuspendedIntegrationEvent;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;

@Component
public class MerchantAvailabilityProjectionEventListener extends AbstractIntegrationEventListener {
    private static final String CONSUMER_NAME = "catalog.project-merchant-availability";
    private static final String STATUS_ACTIVE = "ACTIVE";

    private final CommandBus commandBus;

    public MerchantAvailabilityProjectionEventListener(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("catalogTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("catalogProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
    }

    @EventListener
    public void onMerchantApproved(MerchantApprovedIntegrationEvent event) {
        processDelivery(CONSUMER_NAME, () ->
                upsert(event.merchantId(), STATUS_ACTIVE, event.merchantType(), event.occurredAt()));
    }

    @EventListener
    public void onMerchantSuspended(MerchantSuspendedIntegrationEvent event) {
        processDelivery(CONSUMER_NAME, () ->
                upsert(event.merchantId(), event.status(), event.merchantType(), event.occurredAt()));
    }

    @EventListener
    public void onMerchantReactivated(MerchantReactivatedIntegrationEvent event) {
        processDelivery(CONSUMER_NAME, () ->
                upsert(event.merchantId(), event.status(), event.merchantType(), event.occurredAt()));
    }

    @EventListener
    public void onMerchantClosed(MerchantClosedIntegrationEvent event) {
        processDelivery(CONSUMER_NAME, () ->
                upsert(event.merchantId(), event.status(), event.merchantType(), event.occurredAt()));
    }

    private void upsert(String merchantId, String status, String merchantType, Instant occurredAt) {
        UpsertMerchantAvailabilityCommand command = new UpsertMerchantAvailabilityCommand(
                merchantId,
                status,
                merchantType,
                occurredAt
        );
        commandBus.dispatch(command);
    }
}
