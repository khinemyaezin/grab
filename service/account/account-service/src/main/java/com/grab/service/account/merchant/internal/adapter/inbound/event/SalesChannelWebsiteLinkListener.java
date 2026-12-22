package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

@Component
public class SalesChannelWebsiteLinkListener extends AbstractIntegrationEventListener {
    private static final String CONSUMER_KEY = "merchant.link-channel-storefront";

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public SalesChannelWebsiteLinkListener(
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
    public void onMerchantWebsiteChannelCreated(MerchantWebsiteChannelCreatedIntegrationEvent event) {
        String merchantId = event.merchantId();
        String salesChannelId = event.salesChannelId();
        processDelivery(CONSUMER_KEY, () -> linkChannel(merchantId, salesChannelId));
    }

    @EventListener
    public void onMerchantWebsiteChannelEnabled(MerchantWebsiteChannelEnabledIntegrationEvent event) {
        String merchantId = event.merchantId();
        String salesChannelId = event.salesChannelId();
        processDelivery(CONSUMER_KEY, () -> linkChannel(merchantId, salesChannelId));
    }

    private void linkChannel(String merchantIdValue, String salesChannelIdValue) {
        Id merchantId = idGenerator.convertIdFrom(merchantIdValue);
        Id salesChannelId = idGenerator.convertIdFrom(salesChannelIdValue);
        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, null, salesChannelId);
        commandBus.dispatch(command);
    }
}
