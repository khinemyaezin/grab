package com.grab.service.merchandising.inventory.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

@Component
public class C2cHomeDispatchProvisioningEventListener extends AbstractIntegrationEventListener {

    private static final String CONSUMER_NAME = "inventory.provision-c2c-home-dispatch";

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
    public void onC2cSellerApproved(C2cSellerApprovedIntegrationEvent event) {
        processDelivery(CONSUMER_NAME, () -> {
            ProvisionHomeDispatchLocationCommand command = new ProvisionHomeDispatchLocationCommand(
                    event.merchantId(),
                    event.addressLine1(),
                    event.addressLine2(),
                    event.addressCity(),
                    event.addressRegion(),
                    event.addressPostalCode(),
                    event.addressCountryCode(),
                    null
            );
            commandBus.dispatch(command);
        });
    }

    @EventListener
    public void onMerchantWebsiteChannelCreated(MerchantWebsiteChannelCreatedIntegrationEvent event) {
        processDelivery(CONSUMER_NAME, () -> {
            EnsureHomeDispatchChannelRouteCommand command = new EnsureHomeDispatchChannelRouteCommand(
                    event.merchantId(),
                    event.salesChannelId()
            );
            commandBus.dispatch(command);
        });
    }
}
