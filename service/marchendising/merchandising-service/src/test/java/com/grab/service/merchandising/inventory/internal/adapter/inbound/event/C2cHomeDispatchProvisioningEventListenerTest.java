package com.grab.service.merchandising.inventory.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class C2cHomeDispatchProvisioningEventListenerTest {

    @Test
    void onC2cSellerApproved_validEvent_dispatchesProvisionHomeDispatchLocationCommand() {
        CommandBus commandBus = mock(CommandBus.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
        when(processedEvents.markProcessed(any(), any())).thenReturn(true);
        C2cHomeDispatchProvisioningEventListener listener = new C2cHomeDispatchProvisioningEventListener(
                commandBus, txManager, processedEvents
        );
        Instant now = Instant.parse("2026-12-22T00:00:00Z");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                UUID.randomUUID(), "account.merchant.c2c-seller-approved", "MerchantAccount", "mer-1", 1, now, "{}", "{}"
        );

        OutboxDeliveryContext.run(metadata, () -> listener.onC2cSellerApproved(
                new C2cSellerApprovedIntegrationEvent(
                        "mer-1", "12 Pyay Rd", null, "Yangon", "YG", "11041", "MM", now, 1
                )
        ));

        verify(commandBus).dispatch(new ProvisionHomeDispatchLocationCommand(
                "mer-1", "12 Pyay Rd", null, "Yangon", "YG", "11041", "MM", null
        ));
    }

    @Test
    void onMerchantWebsiteChannelCreated_validEvent_dispatchesEnsureHomeDispatchChannelRouteCommand() {
        CommandBus commandBus = mock(CommandBus.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
        when(processedEvents.markProcessed(any(), any())).thenReturn(true);
        C2cHomeDispatchProvisioningEventListener listener = new C2cHomeDispatchProvisioningEventListener(
                commandBus, txManager, processedEvents
        );
        Instant now = Instant.parse("2026-12-22T00:00:00Z");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                UUID.randomUUID(), "channel.saleschannel.merchant-website-created", "SalesChannel", "ch-1", 1, now, "{}", "{}"
        );

        OutboxDeliveryContext.run(metadata, () -> listener.onMerchantWebsiteChannelCreated(
                new MerchantWebsiteChannelCreatedIntegrationEvent("ch-1", "mer-1", now, 1)
        ));

        verify(commandBus).dispatch(new EnsureHomeDispatchChannelRouteCommand("mer-1", "ch-1"));
    }
}
