package com.grab.service.account.internal.config;

import com.grab.framework.domain.Event;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.framework.security.AuthorityDefinition;
import com.grab.framework.security.ScopeDeclaration;
import com.grab.framework.security.SecurityManifest;
import com.grab.outbox.redpanda.adapter.DefaultRedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.OutboxContextRedpandaMessageHandler;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.redpanda.adapter.consumer.ConfiguredRedpandaMessageFilter;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerErrorHandlerFactory;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.redpanda.adapter.consumer.RedpandaMessageFilter;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.redpanda.adapter.exception.InvalidRedpandaMessageException;
import com.grab.redpanda.adapter.exception.UnsupportedRedpandaMessageException;
import com.grab.redpanda.adapter.message.RedpandaHeaders;
import com.grab.redpanda.adapter.message.RedpandaInboundMessage;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.SendResult;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountRedpandaConsumerPolicyTest {

    private static final String TOPIC = "grab.events.v1";
    private static final String GROUP_ID = "grab.account.events.v1";
    private static final String DEAD_LETTER_TOPIC = "grab.events.v1.grab.account.events.v1.dlt";
    private static final Instant FIXED_NOW = Instant.parse("2026-12-03T12:00:00Z");

    @Mock
    private RedpandaMessageHandler messageHandler;

    @Mock
    private Acknowledgment acknowledgment;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @Mock
    private KafkaOperations<String, byte[]> deadLetterKafkaOperations;

    @Mock
    private Consumer<?, ?> kafkaConsumer;

    @Mock
    private MessageListenerContainer listenerContainer;

    @Test
    void acceptsAllAccountSubscribedManifestTypesAndSkipsIgnoredOrRejectsUnsubscribed() {
        List<String> subscribedEvents = subscribedManifestWireTypes();
        List<String> ignoredEvents = List.of("account.customer.registered");
        RedpandaMessageFilter filter = new ConfiguredRedpandaMessageFilter(subscribedEvents, ignoredEvents);
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        Duration replayWindow = Duration.ofDays(7);
        InboundMessageReader reader = new InboundMessageReader(replayWindow, fixedClock);
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, messageHandler);

        for (String wireType : subscribedEvents) {
            UUID eventId = UUID.randomUUID();
            ConsumerRecord<String, byte[]> record = buildRecord(
                    eventId, wireType, 1, FIXED_NOW, RedpandaHeaders.JSON_CONTENT_TYPE, "{\"ok\":true}");
            listener.onMessage(record, acknowledgment);
        }

        verify(messageHandler, times(5)).handle(any(RedpandaInboundMessage.class));
        verify(acknowledgment, times(5)).acknowledge();

        UUID ignoredId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> ignoredRecord = buildRecord(
                ignoredId, "account.customer.registered", 1, FIXED_NOW,
                RedpandaHeaders.JSON_CONTENT_TYPE, "{\"ignored\":true}");
        Acknowledgment ignoredAck = mock(Acknowledgment.class);

        listener.onMessage(ignoredRecord, ignoredAck);

        verify(ignoredAck).acknowledge();
        verify(messageHandler, times(5)).handle(any(RedpandaInboundMessage.class));

        UUID rejectedId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> unsubscribedRecord = buildRecord(
                rejectedId, "account.merchant.approved", 1, FIXED_NOW,
                RedpandaHeaders.JSON_CONTENT_TYPE, "{}");
        Acknowledgment unsubscribedAck = mock(Acknowledgment.class);

        assertThatThrownBy(() -> listener.onMessage(unsubscribedRecord, unsubscribedAck))
                .isInstanceOf(UnsupportedRedpandaMessageException.class);
        verify(unsubscribedAck, never()).acknowledge();

        UUID wrongVersionId = UUID.randomUUID();
        String identityWireType = AccountRedpandaEventContractsConfig.IDENTITY_SECURITY_MANIFEST_DECLARED;
        ConsumerRecord<String, byte[]> wrongVersionRecord = buildRecord(
                wrongVersionId, identityWireType, 2, FIXED_NOW,
                RedpandaHeaders.JSON_CONTENT_TYPE, "{}");
        Acknowledgment wrongVersionAck = mock(Acknowledgment.class);
        RedpandaEventContractRegistry registry = accountRegistry();
        OutboxContextRedpandaMessageHandler realOutboxHandler = new OutboxContextRedpandaMessageHandler(
                registry, applicationEventPublisher);
        RedpandaConsumerListener contractAwareListener = new RedpandaConsumerListener(
                reader, filter, realOutboxHandler);

        assertThatThrownBy(() -> contractAwareListener.onMessage(wrongVersionRecord, wrongVersionAck))
                .isInstanceOf(UnsupportedRedpandaMessageException.class);
        verify(wrongVersionAck, never()).acknowledge();

        List<String> pinnedEvents = List.of(identityWireType + ":1");
        RedpandaMessageFilter pinnedFilter = new ConfiguredRedpandaMessageFilter(pinnedEvents, List.of());
        RedpandaConsumerListener pinnedListener = new RedpandaConsumerListener(reader, pinnedFilter, messageHandler);
        Acknowledgment pinnedAck = mock(Acknowledgment.class);

        assertThatThrownBy(() -> pinnedListener.onMessage(wrongVersionRecord, pinnedAck))
                .isInstanceOf(UnsupportedRedpandaMessageException.class);
        verify(pinnedAck, never()).acknowledge();
        verify(messageHandler, times(5)).handle(any(RedpandaInboundMessage.class));
    }

    @Test
    void enforcesSevenDayReplayWindowAndRejectsMalformedMessages() {
        List<String> subscribedEvents = subscribedManifestWireTypes();
        RedpandaMessageFilter filter = new ConfiguredRedpandaMessageFilter(subscribedEvents, List.of());
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        Duration replayWindow = Duration.ofDays(7);
        InboundMessageReader reader = new InboundMessageReader(replayWindow, fixedClock);
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, messageHandler);
        String wireType = AccountRedpandaEventContractsConfig.MERCHANT_SECURITY_MANIFEST_DECLARED;

        Instant expiredTimestamp = FIXED_NOW.minus(Duration.ofDays(8));
        UUID expiredId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> expiredRecord = buildRecord(
                expiredId, wireType, 1, expiredTimestamp, RedpandaHeaders.JSON_CONTENT_TYPE, "{}");

        assertThatThrownBy(() -> listener.onMessage(expiredRecord, acknowledgment))
                .isInstanceOf(InvalidRedpandaMessageException.class);

        Instant withinWindowTimestamp = FIXED_NOW.minus(Duration.ofDays(6));
        UUID validId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> validRecord = buildRecord(
                validId, wireType, 1, withinWindowTimestamp, RedpandaHeaders.JSON_CONTENT_TYPE, "{}");

        listener.onMessage(validRecord, acknowledgment);

        verify(messageHandler).handle(any(RedpandaInboundMessage.class));
        verify(acknowledgment).acknowledge();

        ConsumerRecord<String, byte[]> missingEventIdRecord = buildRecordWithRawHeaders(
                null, wireType, "1", FIXED_NOW.toString(),
                RedpandaHeaders.JSON_CONTENT_TYPE, "{}");

        assertThatThrownBy(() -> listener.onMessage(missingEventIdRecord, acknowledgment))
                .isInstanceOf(InvalidRedpandaMessageException.class);

        ConsumerRecord<String, byte[]> invalidUuidRecord = buildRecordWithRawHeaders(
                "not-a-uuid", wireType, "1", FIXED_NOW.toString(),
                RedpandaHeaders.JSON_CONTENT_TYPE, "{}");

        assertThatThrownBy(() -> listener.onMessage(invalidUuidRecord, acknowledgment))
                .isInstanceOf(InvalidRedpandaMessageException.class);

        UUID badContentTypeId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> badContentTypeRecord = buildRecord(
                badContentTypeId, wireType, 1, FIXED_NOW, "text/plain", "{}");

        assertThatThrownBy(() -> listener.onMessage(badContentTypeRecord, acknowledgment))
                .isInstanceOf(InvalidRedpandaMessageException.class);

        RedpandaEventContractRegistry registry = accountRegistry();
        OutboxContextRedpandaMessageHandler outboxHandler = new OutboxContextRedpandaMessageHandler(
                registry, applicationEventPublisher);
        RedpandaInboundMessage corruptJsonInbound = new RedpandaInboundMessage(
                UUID.randomUUID(),
                wireType,
                1,
                "merchant",
                FIXED_NOW,
                "trace-1",
                RedpandaHeaders.JSON_CONTENT_TYPE,
                Map.of(),
                "not-json".getBytes(StandardCharsets.UTF_8),
                "not-json",
                TOPIC,
                0,
                10L
        );

        assertThatThrownBy(() -> outboxHandler.handle(corruptJsonInbound))
                .isInstanceOf(InvalidRedpandaMessageException.class);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deadLetterHandlerRoutesNonRetryableDirectlyAndRetriesTransientFailures() {
        CompletableFuture<SendResult<String, byte[]>> completedFuture = CompletableFuture.completedFuture(null);
        when(deadLetterKafkaOperations.send(any(ProducerRecord.class))).thenReturn(completedFuture);

        Duration zeroBackoff = Duration.ZERO;
        Duration sendTimeout = Duration.ofSeconds(10);
        DefaultErrorHandler errorHandler = RedpandaConsumerErrorHandlerFactory.create(
                deadLetterKafkaOperations,
                DEAD_LETTER_TOPIC,
                GROUP_ID,
                3,
                zeroBackoff,
                sendTimeout
        );

        String wireType = AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED;
        UUID nonRetryableId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> nonRetryableRecord = buildRecord(
                nonRetryableId, wireType, 1, FIXED_NOW, RedpandaHeaders.JSON_CONTENT_TYPE, "{}");
        InvalidRedpandaMessageException nonRetryableException =
                new InvalidRedpandaMessageException("Malformed payload");

        boolean recovered = errorHandler.handleOne(
                nonRetryableException, nonRetryableRecord, kafkaConsumer, listenerContainer);
        assertThat(recovered).isTrue();

        ArgumentCaptor<ProducerRecord<String, byte[]>> dltCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(deadLetterKafkaOperations, times(1)).send(dltCaptor.capture());

        ProducerRecord<String, byte[]> firstDltRecord = dltCaptor.getValue();
        String firstDltTopic = firstDltRecord.topic();
        assertThat(firstDltTopic).isEqualTo(DEAD_LETTER_TOPIC);
        Headers firstHeaders = firstDltRecord.headers();
        assertHeaderEquals(firstHeaders, RedpandaHeaders.FAILED_CONSUMER_GROUP, GROUP_ID);
        assertHeaderEquals(firstHeaders, RedpandaHeaders.FAILURE_CLASSIFICATION, "NON_RETRYABLE");

        UUID transientId = UUID.randomUUID();
        ConsumerRecord<String, byte[]> transientRecord = buildRecord(
                transientId, wireType, 1, FIXED_NOW, RedpandaHeaders.JSON_CONTENT_TYPE, "{}");
        IllegalStateException transientException = new IllegalStateException("Transient DB error");

        boolean attempt1 = errorHandler.handleOne(transientException, transientRecord, kafkaConsumer, listenerContainer);
        boolean attempt2 = errorHandler.handleOne(transientException, transientRecord, kafkaConsumer, listenerContainer);
        boolean attempt3 = errorHandler.handleOne(transientException, transientRecord, kafkaConsumer, listenerContainer);
        boolean attempt4 = errorHandler.handleOne(transientException, transientRecord, kafkaConsumer, listenerContainer);

        assertThat(attempt1).isFalse();
        assertThat(attempt2).isFalse();
        assertThat(attempt3).isFalse();
        assertThat(attempt4).isTrue();

        ArgumentCaptor<ProducerRecord<String, byte[]>> allDltCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(deadLetterKafkaOperations, times(2)).send(allDltCaptor.capture());

        List<ProducerRecord<String, byte[]>> capturedDltRecords = allDltCaptor.getAllValues();
        ProducerRecord<String, byte[]> retryExhaustedDltRecord = capturedDltRecords.get(1);
        Headers retryHeaders = retryExhaustedDltRecord.headers();
        assertHeaderEquals(retryHeaders, RedpandaHeaders.FAILED_CONSUMER_GROUP, GROUP_ID);
        assertHeaderEquals(retryHeaders, RedpandaHeaders.FAILURE_CLASSIFICATION, "RETRY_EXHAUSTED");
    }

    @Test
    void outboxContextHandlerDeserializesEachAccountContractIntoApplicationEventPublisher() {
        RedpandaEventContractRegistry registry = accountRegistry();
        OutboxContextRedpandaMessageHandler handler = new OutboxContextRedpandaMessageHandler(
                registry, applicationEventPublisher);
        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();

        SecurityManifest manifest = new SecurityManifest(
                "identity",
                1,
                List.of(new ScopeDeclaration("identity.platform", "global")),
                List.of(new AuthorityDefinition("IDENTITY_ADMIN", "Identity Admin", "Manage identity")),
                List.of()
        );
        IdentitySecurityManifestDeclaredIntegrationEvent sourceEvent =
                new IdentitySecurityManifestDeclaredIntegrationEvent(manifest, "evt-id-1");
        SerializedEvent serialized = serializer.serialize(sourceEvent);
        String payload = serialized.payload();
        byte[] rawPayload = payload.getBytes(StandardCharsets.UTF_8);
        UUID messageId = UUID.randomUUID();

        RedpandaInboundMessage inboundMessage = new RedpandaInboundMessage(
                messageId,
                AccountRedpandaEventContractsConfig.IDENTITY_SECURITY_MANIFEST_DECLARED,
                1,
                "identity",
                FIXED_NOW,
                "trace-id-1",
                RedpandaHeaders.JSON_CONTENT_TYPE,
                Map.of(),
                rawPayload,
                payload,
                TOPIC,
                0,
                0L
        );

        handler.handle(inboundMessage);

        ArgumentCaptor<Event> publishedCaptor = ArgumentCaptor.forClass(Event.class);
        verify(applicationEventPublisher).publishEvent(publishedCaptor.capture());
        Event publishedEvent = publishedCaptor.getValue();
        assertThat(publishedEvent).isInstanceOf(IdentitySecurityManifestDeclaredIntegrationEvent.class);

        Optional<UUID> activeEventId = OutboxDeliveryContext.currentEventId();
        assertThat(activeEventId).isEmpty();
    }

    private static List<String> subscribedManifestWireTypes() {
        return List.of(
                AccountRedpandaEventContractsConfig.IDENTITY_SECURITY_MANIFEST_DECLARED,
                AccountRedpandaEventContractsConfig.MERCHANT_SECURITY_MANIFEST_DECLARED,
                AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED,
                AccountRedpandaEventContractsConfig.INVENTORY_SECURITY_MANIFEST_DECLARED,
                AccountRedpandaEventContractsConfig.SALES_CHANNEL_SECURITY_MANIFEST_DECLARED
        );
    }

    private static RedpandaEventContractRegistry accountRegistry() {
        AccountRedpandaEventContractsConfig contractsConfig = new AccountRedpandaEventContractsConfig();
        RedpandaEventContractContributor contributor = contractsConfig.accountRedpandaEventContractContributor();
        Collection<RedpandaEventContract<?>> contracts = contributor.contracts();
        return new DefaultRedpandaEventContractRegistry(contracts);
    }

    private static ConsumerRecord<String, byte[]> buildRecord(
            UUID eventId,
            String eventType,
            int schemaVersion,
            Instant occurredAt,
            String contentType,
            String payload
    ) {
        String eventIdText = eventId.toString();
        String schemaVersionText = Integer.toString(schemaVersion);
        String occurredAtText = occurredAt.toString();
        return buildRecordWithRawHeaders(eventIdText, eventType, schemaVersionText, occurredAtText, contentType, payload);
    }

    private static ConsumerRecord<String, byte[]> buildRecordWithRawHeaders(
            String eventId,
            String eventType,
            String schemaVersion,
            String occurredAt,
            String contentType,
            String payload
    ) {
        RecordHeaders headers = new RecordHeaders();
        addHeaderIfPresent(headers, RedpandaHeaders.EVENT_ID, eventId);
        addHeaderIfPresent(headers, RedpandaHeaders.EVENT_TYPE, eventType);
        addHeaderIfPresent(headers, RedpandaHeaders.SCHEMA_VERSION, schemaVersion);
        addHeaderIfPresent(headers, RedpandaHeaders.OCCURRED_AT, occurredAt);
        addHeaderIfPresent(headers, RedpandaHeaders.CONTENT_TYPE, contentType);
        byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
        return new ConsumerRecord<>(
                TOPIC,
                0,
                0L,
                FIXED_NOW.toEpochMilli(),
                TimestampType.CREATE_TIME,
                0,
                payloadBytes.length,
                "key",
                payloadBytes,
                headers,
                Optional.empty()
        );
    }

    private static void addHeaderIfPresent(RecordHeaders headers, String key, String value) {
        if (value == null) {
            return;
        }
        byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
        headers.add(key, encoded);
    }

    private static void assertHeaderEquals(Headers headers, String name, String expectedValue) {
        Header header = headers.lastHeader(name);
        assertThat(header).isNotNull();
        byte[] raw = header.value();
        String actualValue = new String(raw, StandardCharsets.UTF_8);
        assertThat(actualValue).isEqualTo(expectedValue);
    }
}
