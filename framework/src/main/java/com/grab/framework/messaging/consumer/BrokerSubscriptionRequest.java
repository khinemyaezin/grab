package com.grab.framework.messaging.consumer;

import java.time.Duration;
import java.util.Objects;

public record BrokerSubscriptionRequest(
        String topic,
        BrokerDeliveryMode deliveryMode,
        String groupId,
        int concurrency,
        Duration replayWindow,
        String deadLetterTopic,
        BrokerMessageFilter filter
) {

    public BrokerSubscriptionRequest {
        Objects.requireNonNull(topic, "topic is required");
        if (topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        topic = topic.trim();
        deliveryMode = Objects.requireNonNull(deliveryMode, "deliveryMode is required");
        Objects.requireNonNull(groupId, "groupId is required");
        if (groupId.isBlank()) {
            throw new IllegalArgumentException("groupId must not be blank");
        }
        groupId = groupId.trim();
        if (concurrency < 1) {
            throw new IllegalArgumentException("concurrency must be at least 1");
        }
        if (replayWindow != null && replayWindow.isNegative()) {
            throw new IllegalArgumentException("replayWindow must not be negative");
        }
        deadLetterTopic = deadLetterTopic == null || deadLetterTopic.isBlank() ? null : deadLetterTopic.trim();
        filter = filter != null ? filter : BrokerMessageFilter.acceptAll();
    }

    public BrokerSubscriptionRequest(
            String topic,
            BrokerDeliveryMode deliveryMode,
            String groupId,
            int concurrency,
            Duration replayWindow,
            BrokerMessageFilter filter
    ) {
        this(topic, deliveryMode, groupId, concurrency, replayWindow, null, filter);
    }

    public static BrokerSubscriptionRequest broadcast(String topic, String groupIdPrefix, int concurrency) {
        BrokerMessageFilter acceptAllFilter = BrokerMessageFilter.acceptAll();
        return new BrokerSubscriptionRequest(
                topic,
                BrokerDeliveryMode.BROADCAST,
                groupIdPrefix,
                concurrency,
                Duration.ZERO,
                null,
                acceptAllFilter
        );
    }

    public static BrokerSubscriptionRequest competing(
            String topic,
            String groupId,
            int concurrency,
            Duration replayWindow,
            BrokerMessageFilter filter
    ) {
        return new BrokerSubscriptionRequest(
                topic,
                BrokerDeliveryMode.COMPETING,
                groupId,
                concurrency,
                replayWindow,
                null,
                filter
        );
    }

    public static BrokerSubscriptionRequest competing(
            String topic,
            String groupId,
            int concurrency,
            Duration replayWindow,
            String deadLetterTopic,
            BrokerMessageFilter filter
    ) {
        return new BrokerSubscriptionRequest(
                topic,
                BrokerDeliveryMode.COMPETING,
                groupId,
                concurrency,
                replayWindow,
                deadLetterTopic,
                filter
        );
    }
}
