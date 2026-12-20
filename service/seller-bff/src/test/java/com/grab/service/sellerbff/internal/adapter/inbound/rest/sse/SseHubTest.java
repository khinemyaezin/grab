package com.grab.service.sellerbff.internal.adapter.inbound.rest.sse;

import com.grab.framework.messaging.consumer.BrokerDeliveryMode;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.consumer.BrokerSubscription;
import com.grab.framework.messaging.consumer.BrokerSubscriptionRequest;
import com.grab.framework.messaging.consumer.MessageBrokerSubscriber;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class SseHubTest {

    @Test
    void enforcesMaxConnectionsPerSubscriberAndSupportsBroadcastDeliveryAndHeartbeats() {
        SellerSseProperties properties = new SellerSseProperties();
        properties.setMaxConnectionsPerSubscriber(2);
        SseHub hub = new SseHub(properties, Runnable::run);

        SseEmitter first = hub.open("user-1", "merchant-1", null);
        SseEmitter second = hub.open("user-1", "merchant-1", null);
        assertThat(first).isNotNull();
        assertThat(second).isNotNull();
        assertThat(hub.activeConnectionCount()).isEqualTo(2);

        SseEmitter third = hub.open("user-1", "merchant-1", null);
        assertThat(third).isNotNull();
        assertThat(hub.activeConnectionCount()).isEqualTo(2);

        assertThatCode(() -> hub.publish(
                "user-1",
                "merchant-1",
                UUID.randomUUID().toString(),
                "workflow",
                "{\"status\":\"COMPLETED\"}"
        )).doesNotThrowAnyException();

        assertThatCode(hub::sendHeartbeats).doesNotThrowAnyException();
    }

    @Test
    void subscriberSubscribesInBroadcastModeAndRoutesBrokerMessagesToSseHub() {
        SellerSseProperties properties = new SellerSseProperties();
        properties.setTopic("grab.notifications.v1");
        properties.setGroupPrefix("seller-bff.notifications");
        properties.setConcurrency(2);
        SseHub hub = new SseHub(properties, Runnable::run);
        hub.open("user-42", "merchant-9", null);

        AtomicReference<BrokerSubscriptionRequest> capturedRequest = new AtomicReference<>();
        AtomicReference<BrokerMessageHandler> capturedHandler = new AtomicReference<>();
        AtomicBoolean unsubscribed = new AtomicBoolean(false);
        MessageBrokerSubscriber stubBrokerSubscriber = (request, handler) -> {
            capturedRequest.set(request);
            capturedHandler.set(handler);
            return new BrokerSubscription() {
                @Override
                public boolean isActive() {
                    return !unsubscribed.get();
                }

                @Override
                public void unsubscribe() {
                    unsubscribed.set(true);
                }
            };
        };

        SellerUiEventSubscriber subscriber = new SellerUiEventSubscriber(
                providerOf(stubBrokerSubscriber),
                hub,
                properties
        );
        subscriber.start();

        BrokerSubscriptionRequest request = capturedRequest.get();
        assertThat(request).isNotNull();
        assertThat(request.topic()).isEqualTo("grab.notifications.v1");
        assertThat(request.deliveryMode()).isEqualTo(BrokerDeliveryMode.BROADCAST);
        assertThat(request.groupId()).isEqualTo("seller-bff.notifications");
        assertThat(request.concurrency()).isEqualTo(2);

        byte[] payloadBytes = "{\"workflowId\":\"wf-1\"}".getBytes(StandardCharsets.UTF_8);
        BrokerInboundMessage inbound = new BrokerInboundMessage(
                UUID.randomUUID(),
                "workflow.terminal.ui-event",
                1,
                "merchant-9:user-42",
                Instant.now(),
                "trace-1",
                BrokerHeaders.JSON_CONTENT_TYPE,
                Map.of(
                        BrokerHeaders.TARGET_RECIPIENT_ID, "user-42",
                        BrokerHeaders.TARGET_SCOPE_ID, "merchant-9",
                        BrokerHeaders.EVENT_NAME, "workflow"
                ),
                payloadBytes,
                "{\"workflowId\":\"wf-1\"}",
                "grab.notifications.v1",
                0,
                0L
        );
        assertThatCode(() -> capturedHandler.get().handle(inbound)).doesNotThrowAnyException();

        subscriber.stop();
        assertThat(unsubscribed).isTrue();
        assertThat(subscriber.isRunning()).isFalse();
    }

    private static ObjectProvider<MessageBrokerSubscriber> providerOf(MessageBrokerSubscriber subscriber) {
        return new ObjectProvider<>() {
            @Override
            public MessageBrokerSubscriber getObject(Object... args) {
                return subscriber;
            }

            @Override
            public MessageBrokerSubscriber getIfAvailable() {
                return subscriber;
            }

            @Override
            public MessageBrokerSubscriber getIfUnique() {
                return subscriber;
            }

            @Override
            public MessageBrokerSubscriber getObject() {
                return subscriber;
            }

            @Override
            public Stream<MessageBrokerSubscriber> orderedStream() {
                return subscriber == null ? Stream.empty() : Stream.of(subscriber);
            }
        };
    }
}
