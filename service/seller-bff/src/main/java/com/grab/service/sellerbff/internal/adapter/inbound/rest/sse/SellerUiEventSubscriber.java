package com.grab.service.sellerbff.internal.adapter.inbound.rest.sse;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.messaging.consumer.BrokerSubscription;
import com.grab.framework.messaging.consumer.BrokerSubscriptionRequest;
import com.grab.framework.messaging.consumer.MessageBrokerSubscriber;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class SellerUiEventSubscriber implements SmartLifecycle {

    private static final Logger log = Loggers.getLogger(SellerUiEventSubscriber.class);

    private final ObjectProvider<MessageBrokerSubscriber> brokerSubscriberProvider;
    private final SseHub sseHub;
    private final SellerSseProperties properties;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicReference<BrokerSubscription> activeSubscription = new AtomicReference<>();

    public SellerUiEventSubscriber(
            ObjectProvider<MessageBrokerSubscriber> brokerSubscriberProvider,
            SseHub sseHub,
            SellerSseProperties properties
    ) {
        this.brokerSubscriberProvider = Objects.requireNonNull(
                brokerSubscriberProvider,
                "brokerSubscriberProvider is required"
        );
        this.sseHub = Objects.requireNonNull(sseHub, "sseHub is required");
        this.properties = Objects.requireNonNull(properties, "properties is required");
    }

    @Override
    public void start() {
        boolean transitioned = running.compareAndSet(false, true);
        if (!transitioned) {
            return;
        }
        if (!properties.isEnabled()) {
            return;
        }
        MessageBrokerSubscriber brokerSubscriber = brokerSubscriberProvider.getIfAvailable();
        if (brokerSubscriber == null) {
            log.info("MessageBrokerSubscriber unavailable; seller UI event stream running without broker fanout");
            return;
        }
        String topic = properties.getTopic();
        String groupPrefix = properties.getGroupPrefix();
        int concurrency = properties.getConcurrency();
        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.broadcast(topic, groupPrefix, concurrency);
        BrokerSubscription subscription = brokerSubscriber.subscribe(request, this::onBrokerMessage);
        activeSubscription.set(subscription);
    }

    @Override
    public void stop() {
        boolean transitioned = running.compareAndSet(true, false);
        if (!transitioned) {
            return;
        }
        BrokerSubscription subscription = activeSubscription.getAndSet(null);
        if (subscription != null) {
            subscription.unsubscribe();
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public boolean isAutoStartup() {
        boolean enabled = properties.isEnabled();
        boolean autoSubscribe = properties.isAutoSubscribe();
        return enabled && autoSubscribe;
    }

    void onBrokerMessage(BrokerInboundMessage message) {
        Map<String, String> headers = message.headers();
        String recipientId = headers.get(BrokerHeaders.TARGET_RECIPIENT_ID);
        if (recipientId == null || recipientId.isBlank()) {
            return;
        }
        String scopeId = headers.get(BrokerHeaders.TARGET_SCOPE_ID);
        String eventName = headers.get(BrokerHeaders.EVENT_NAME);
        UUID messageId = message.messageId();
        String eventId = messageId.toString();
        String payload = message.payload();
        sseHub.publish(recipientId, scopeId, eventId, eventName, payload);
    }
}
