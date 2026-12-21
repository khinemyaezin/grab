package com.grab.service.channel.discovery.internal.adapter.inbound.event;

import com.grab.discovery.application.model.write.ProjectDiscoveryProductCommand;
import com.grab.discovery.application.model.write.ProjectDiscoveryProductCommand.RefreshChannel;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.StorefrontStatusChangedIntegrationEvent;
import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Optional;

@Component
public class StorefrontDiscoveryEventListener extends AbstractIntegrationEventListener {

    private static final String CONSUMER = "discovery.sync-storefront-availability";

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final IdGenerator idGenerator;

    public StorefrontDiscoveryEventListener(
            @Qualifier("channelCommandBus") CommandBus commandBus,
            @Qualifier("channelQueryBus") QueryBus queryBus,
            IdGenerator idGenerator,
            @Qualifier("discoveryTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("discoveryProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.idGenerator = idGenerator;
    }

    @EventListener
    public void onStorefrontStatusChanged(StorefrontStatusChangedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            if (event.merchantId() == null || event.merchantId().isBlank()) {
                return;
            }
            Id merchantId = idGenerator.convertIdFrom(event.merchantId());
            Optional<SalesChannelResult> channelOpt = queryBus.dispatch(new FindWebsiteChannelByMerchantQuery(merchantId));
            if (channelOpt == null || channelOpt.isEmpty()) {
                return;
            }
            Id channelId = idGenerator.convertIdFrom(channelOpt.get().salesChannelId());
            commandBus.dispatch(new ProjectDiscoveryProductCommand(new RefreshChannel(channelId, event.occurredAt())));
        });
    }
}
