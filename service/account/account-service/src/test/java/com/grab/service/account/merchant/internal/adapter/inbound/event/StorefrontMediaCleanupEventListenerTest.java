package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.service.contract.event.account.merchant.StorefrontBrandingUpdatedIntegrationEvent;
import com.merchant.application.model.write.DeleteStorefrontMediaObjectsCommand;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StorefrontMediaCleanupEventListenerTest {

    @Test
    void onStorefrontBrandingUpdated_dispatchesDeleteCommandWhenMediaReplaced() {
        CommandBus commandBus = mock(CommandBus.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(processedEvents.markProcessed(anyString(), any(UUID.class))).thenReturn(true);

        StorefrontMediaCleanupEventListener listener =
                new StorefrontMediaCleanupEventListener(commandBus, txManager, processedEvents);
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        StorefrontBrandingUpdatedIntegrationEvent event = new StorefrontBrandingUpdatedIntegrationEvent(
                "sf-1",
                "mer-1",
                "Old Shop",
                "New Shop",
                "old-shop",
                "new-shop",
                "Bio",
                "https://cdn.example.com/new-logo.png",
                null,
                List.of("merchants/mer-1/storefronts/sf-1/logo/old.png"),
                2L,
                now
        );

        OutboxDeliveryContext.run(metadata(now), () -> listener.onStorefrontBrandingUpdated(event));

        ArgumentCaptor<DeleteStorefrontMediaObjectsCommand> captor =
                ArgumentCaptor.forClass(DeleteStorefrontMediaObjectsCommand.class);
        verify(commandBus).dispatch(captor.capture());
        assertThat(captor.getValue().storageKeys())
                .containsExactly("merchants/mer-1/storefronts/sf-1/logo/old.png");
    }

    @Test
    void onStorefrontBrandingUpdated_skipsDispatchWhenNoReplacedMediaKeys() {
        CommandBus commandBus = mock(CommandBus.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(processedEvents.markProcessed(anyString(), any(UUID.class))).thenReturn(true);

        StorefrontMediaCleanupEventListener listener =
                new StorefrontMediaCleanupEventListener(commandBus, txManager, processedEvents);
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        StorefrontBrandingUpdatedIntegrationEvent event = new StorefrontBrandingUpdatedIntegrationEvent(
                "sf-1",
                "mer-1",
                "Old Shop",
                "New Shop",
                "old-shop",
                "new-shop",
                "Bio",
                null,
                null,
                List.of(),
                2L,
                now
        );

        OutboxDeliveryContext.run(metadata(now), () -> listener.onStorefrontBrandingUpdated(event));

        verify(commandBus, never()).dispatch(any());
    }

    private static OutboxDispatchMetadata metadata(Instant now) {
        return new OutboxDispatchMetadata(
                UUID.randomUUID(),
                StorefrontBrandingUpdatedIntegrationEvent.class.getName(),
                "Storefront",
                "sf-1",
                1,
                now,
                "{}",
                "{\"contentType\":\"application/json\"}"
        );
    }
}
