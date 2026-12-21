package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelEnabledIntegrationEvent;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

@Component
public class SalesChannelWebsiteLinkListener extends AbstractIntegrationEventListener {
    private static final String CONSUMER_KEY = "merchant.link-channel-storefront";
    private static final String WEBSITE_TYPE = "WEBSITE";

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
    public void onSalesChannelCreated(SalesChannelCreatedIntegrationEvent event) {
        String type = event.type();
        String merchantId = event.merchantId();
        if (!isMerchantWebsite(type, merchantId)) {
            return;
        }
        String salesChannelId = event.salesChannelId();
        processDelivery(CONSUMER_KEY, () -> linkChannel(merchantId, salesChannelId));
    }

    @EventListener
    public void onSalesChannelEnabled(SalesChannelEnabledIntegrationEvent event) {
        String type = event.type();
        String merchantId = event.merchantId();
        if (!isMerchantWebsite(type, merchantId)) {
            return;
        }
        String salesChannelId = event.salesChannelId();
        processDelivery(CONSUMER_KEY, () -> linkChannel(merchantId, salesChannelId));
    }

    private boolean isMerchantWebsite(String type, String merchantId) {
        if (!WEBSITE_TYPE.equalsIgnoreCase(type)) {
            return false;
        }
        return merchantId != null && !merchantId.isBlank();
    }

    private void linkChannel(String merchantIdValue, String salesChannelIdValue) {
        Id merchantId = idGenerator.convertIdFrom(merchantIdValue);
        Id salesChannelId = idGenerator.convertIdFrom(salesChannelIdValue);
        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, null, salesChannelId);
        commandBus.dispatch(command);
    }
}
