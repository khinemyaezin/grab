package com.grab.service.merchandising.inventory.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelCreatedIntegrationEvent;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

@Component
public class C2cHomeDispatchProvisioningEventListener extends AbstractIntegrationEventListener {

    private static final String CONSUMER_NAME = "inventory.provision-c2c-home-dispatch";
    private static final String C2C_SELLER_TYPE = "C2C_SELLER";
    private static final String WEBSITE_CHANNEL_TYPE = "WEBSITE";

    private final CommandBus commandBus;

    public C2cHomeDispatchProvisioningEventListener(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("inventoryTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("inventoryProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
    }

    @EventListener
    public void onMerchantApproved(MerchantApprovedIntegrationEvent event) {
        if (!C2C_SELLER_TYPE.equalsIgnoreCase(event.merchantType())) {
            return;
        }
        processDelivery(CONSUMER_NAME, () -> {
            String countryCode = resolveCountryCode(event);
            ProvisionHomeDispatchLocationCommand command = new ProvisionHomeDispatchLocationCommand(
                    event.merchantId(),
                    event.addressLine1(),
                    event.addressLine2(),
                    event.addressCity(),
                    event.addressRegion(),
                    event.addressPostalCode(),
                    countryCode,
                    null
            );
            commandBus.dispatch(command);
        });
    }

    @EventListener
    public void onSalesChannelCreated(SalesChannelCreatedIntegrationEvent event) {
        if (!WEBSITE_CHANNEL_TYPE.equalsIgnoreCase(event.type())) {
            return;
        }
        String merchantId = event.merchantId();
        if (merchantId == null || merchantId.isBlank()) {
            return;
        }
        processDelivery(CONSUMER_NAME, () -> {
            EnsureHomeDispatchChannelRouteCommand command = new EnsureHomeDispatchChannelRouteCommand(
                    merchantId,
                    event.salesChannelId()
            );
            commandBus.dispatch(command);
        });
    }

    private String resolveCountryCode(MerchantApprovedIntegrationEvent event) {
        String addressCountry = event.addressCountryCode();
        if (addressCountry != null && !addressCountry.isBlank()) {
            return addressCountry;
        }
        return event.primaryMarketCountryCode();
    }
}
