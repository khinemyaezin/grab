package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalesChannelWebsiteLinkListenerTest {

    @Test
    void onMerchantWebsiteChannelCreated_validEvent_dispatchesLinkDefaultStorefrontChannelCommand() {
        CommandBus commandBus = mock(CommandBus.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        when(idGenerator.convertIdFrom("mer-1")).thenReturn(new CommonId("mer-1"));
        when(idGenerator.convertIdFrom("ch-1")).thenReturn(new CommonId("ch-1"));
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
        when(processedEvents.markProcessed(any(), any())).thenReturn(true);
        SalesChannelWebsiteLinkListener listener = new SalesChannelWebsiteLinkListener(
                commandBus, idGenerator, txManager, processedEvents
        );
        Instant now = Instant.parse("2026-12-22T00:00:00Z");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                UUID.randomUUID(), "channel.saleschannel.merchant-website-created", "SalesChannel", "ch-1", 1, now, "{}", "{}"
        );

        OutboxDeliveryContext.run(metadata, () -> listener.onMerchantWebsiteChannelCreated(
                new MerchantWebsiteChannelCreatedIntegrationEvent("ch-1", "mer-1", now, 1)
        ));

        verify(commandBus).dispatch(new LinkDefaultStorefrontChannelCommand(
                new CommonId("mer-1"), null, new CommonId("ch-1")
        ));
    }

    @Test
    void onMerchantWebsiteChannelEnabled_validEvent_dispatchesLinkDefaultStorefrontChannelCommand() {
        CommandBus commandBus = mock(CommandBus.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        when(idGenerator.convertIdFrom("mer-1")).thenReturn(new CommonId("mer-1"));
        when(idGenerator.convertIdFrom("ch-1")).thenReturn(new CommonId("ch-1"));
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
        when(processedEvents.markProcessed(any(), any())).thenReturn(true);
        SalesChannelWebsiteLinkListener listener = new SalesChannelWebsiteLinkListener(
                commandBus, idGenerator, txManager, processedEvents
        );
        Instant now = Instant.parse("2026-12-22T00:00:00Z");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                UUID.randomUUID(), "channel.saleschannel.merchant-website-enabled", "SalesChannel", "ch-1", 1, now, "{}", "{}"
        );

        OutboxDeliveryContext.run(metadata, () -> listener.onMerchantWebsiteChannelEnabled(
                new MerchantWebsiteChannelEnabledIntegrationEvent("ch-1", "mer-1", now, 1)
        ));

        verify(commandBus).dispatch(new LinkDefaultStorefrontChannelCommand(
                new CommonId("mer-1"), null, new CommonId("ch-1")
        ));
    }
}
