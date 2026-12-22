package com.grab.service.channel.discovery.internal.adapter.inbound.event;

import com.grab.discovery.application.model.write.SyncDiscoveryMerchantProfileCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.IdGenerator;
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
public class MerchantProfileDiscoveryEventListener extends AbstractIntegrationEventListener {

    private static final String CONSUMER = "discovery.sync-merchant-profile";

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public MerchantProfileDiscoveryEventListener(
            @Qualifier("channelCommandBus") CommandBus commandBus,
            IdGenerator idGenerator,
            @Qualifier("discoveryTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("discoveryProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
        this.idGenerator = idGenerator;
    }

    @EventListener
    public void onMerchantApproved(MerchantApprovedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> sync(event.merchantId(), event.merchantType(), event.occurredAt()));
    }

    @EventListener
    public void onMerchantSuspended(MerchantSuspendedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> sync(event.merchantId(), event.merchantType(), event.occurredAt()));
    }

    @EventListener
    public void onMerchantReactivated(MerchantReactivatedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> sync(event.merchantId(), event.merchantType(), event.occurredAt()));
    }

    @EventListener
    public void onMerchantClosed(MerchantClosedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> sync(event.merchantId(), event.merchantType(), event.occurredAt()));
    }

    private void sync(String merchantId, String merchantType, Instant occurredAt) {
        if (merchantId == null || merchantId.isBlank() || merchantType == null || merchantType.isBlank()) {
            return;
        }
        commandBus.dispatch(new SyncDiscoveryMerchantProfileCommand(
                idGenerator.convertIdFrom(merchantId),
                merchantType,
                occurredAt
        ));
    }
}
