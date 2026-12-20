package com.grab.framework.messaging;

import com.grab.framework.messaging.consumer.BrokerDeliveryMode;
import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerSubscriptionRequest;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrokerContractTest {

    @Test
    void broadcastFactoryProducesZeroReplayWindowAndAcceptAllFilter() {
        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.broadcast(
                " grab.notifications.v1 ",
                " seller-bff.notifications ",
                2
        );

        String topic = request.topic();
        String groupId = request.groupId();
        BrokerDeliveryMode deliveryMode = request.deliveryMode();
        int concurrency = request.concurrency();
        Duration replayWindow = request.replayWindow();
        String deadLetterTopic = request.deadLetterTopic();
        BrokerMessageFilter filter = request.filter();
        BrokerMessageFilter.FilterDecision decision = filter.evaluate("any.event", 1);

        assertThat(topic).isEqualTo("grab.notifications.v1");
        assertThat(groupId).isEqualTo("seller-bff.notifications");
        assertThat(deliveryMode).isEqualTo(BrokerDeliveryMode.BROADCAST);
        assertThat(concurrency).isEqualTo(2);
        assertThat(replayWindow).isEqualTo(Duration.ZERO);
        assertThat(deadLetterTopic).isNull();
        assertThat(decision).isEqualTo(BrokerMessageFilter.FilterDecision.ACCEPT);
    }

    @Test
    void competingFactoryTrimsOptionalDeadLetterTopic() {
        BrokerMessageFilter acceptAll = BrokerMessageFilter.acceptAll();
        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.competing(
                "grab.events.v1",
                "grab.account.events.v1",
                2,
                Duration.ofDays(7),
                " grab.events.custom.dlt ",
                acceptAll
        );

        assertThat(request.deliveryMode()).isEqualTo(BrokerDeliveryMode.COMPETING);
        assertThat(request.deadLetterTopic()).isEqualTo("grab.events.custom.dlt");
    }

    @Test
    void invalidConcurrencyAndNegativeReplayWindowAreRejected() {
        assertThatThrownBy(() -> BrokerSubscriptionRequest.broadcast("grab.notifications.v1", "group", 0))
                .isInstanceOf(IllegalArgumentException.class);
        BrokerMessageFilter acceptAll = BrokerMessageFilter.acceptAll();
        assertThatThrownBy(() -> BrokerSubscriptionRequest.competing(
                "grab.events.v1",
                "group",
                1,
                Duration.ofSeconds(-1),
                acceptAll
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void outboundMessageNormalizesBlankPartitionKeyAndTraceIdToNull() {
        UUID messageId = UUID.randomUUID();
        Instant now = Instant.now();
        BrokerOutboundMessage message = new BrokerOutboundMessage(
                messageId,
                " sample.event ",
                1,
                "   ",
                now,
                "   ",
                "{\"ok\":true}"
        );

        assertThat(message.eventType()).isEqualTo("sample.event");
        assertThat(message.partitionKey()).isNull();
        assertThat(message.traceId()).isNull();
    }
}
