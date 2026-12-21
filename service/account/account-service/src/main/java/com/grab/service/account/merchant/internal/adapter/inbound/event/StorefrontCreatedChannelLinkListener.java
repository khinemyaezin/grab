package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

@Component
public class StorefrontCreatedChannelLinkListener extends AbstractIntegrationEventListener {
    private static final String CONSUMER_KEY = "merchant.link-storefront-channel";
    private static final String ACTIVE_STATUS = "ACTIVE";

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public StorefrontCreatedChannelLinkListener(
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
    public void onStorefrontCreated(StorefrontCreatedIntegrationEvent event) {
        if (!ACTIVE_STATUS.equalsIgnoreCase(event.status())) {
            return;
        }
        processDelivery(CONSUMER_KEY, () -> linkStorefront(event));
    }

    private void linkStorefront(StorefrontCreatedIntegrationEvent event) {
        Id merchantId = idGenerator.convertIdFrom(event.merchantId());
        Id storefrontId = idGenerator.convertIdFrom(event.storefrontId());
        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, storefrontId, null);
        commandBus.dispatch(command);
    }
}
