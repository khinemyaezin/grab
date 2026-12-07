package com.grab.redpanda.adapter;

import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerSubscription;
import com.grab.framework.messaging.consumer.BrokerSubscriptionRequest;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.redpanda.adapter.config.RedpandaProperties;
import com.grab.redpanda.adapter.consumer.RedpandaDeadLetterHeaders;
import com.grab.redpanda.adapter.consumer.RedpandaMessageBrokerSubscriber;
import com.grab.redpanda.adapter.publisher.KafkaTemplateRedpandaPublisher;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig
@EmbeddedKafka(
        kraft = true,
        partitions = 1,
        topics = {
                RedpandaEmbeddedKafkaRoundtripTest.EVENTS_TOPIC,
                RedpandaEmbeddedKafkaRoundtripTest.DLT_TOPIC
        }
)
class RedpandaEmbeddedKafkaRoundtripTest {

    static final String EVENTS_TOPIC = "grab.roundtrip.events.v1";
    static final String GROUP_ID = "grab.roundtrip.group.v1";
    static final String DLT_TOPIC = EVENTS_TOPIC + "." + GROUP_ID + ".dlt";

    @Autowired
    private EmbeddedKafkaBroker broker;

    @Test
    void publishesConsumesRetriesAndDeadLettersAgainstEmbeddedKafka() throws Exception {
        String brokers = broker.getBrokersAsString();
        Map<String, Object> stringProducerProps = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class
        );
        DefaultKafkaProducerFactory<String, String> stringProducerFactory =
                new DefaultKafkaProducerFactory<>(stringProducerProps);
        KafkaTemplate<String, String> stringTemplate = new KafkaTemplate<>(stringProducerFactory);
        KafkaTemplateRedpandaPublisher publisher = new KafkaTemplateRedpandaPublisher(
                stringTemplate,
                EVENTS_TOPIC,
                Duration.ofSeconds(10)
        );

        Map<String, Object> dltProducerProps = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class
        );
        DefaultKafkaProducerFactory<String, byte[]> dltProducerFactory =
                new DefaultKafkaProducerFactory<>(dltProducerProps);
        KafkaTemplate<String, byte[]> dltTemplate = new KafkaTemplate<>(dltProducerFactory);

        KafkaProperties kafkaProperties = new KafkaProperties();
        kafkaProperties.setBootstrapServers(List.of(brokers));
        RedpandaProperties redpandaProperties = new RedpandaProperties();
        RedpandaProperties.ConsumerProperties consumerProps = redpandaProperties.getConsumer();
        consumerProps.setRetryAttempts(1);
        consumerProps.setRetryBackoff(Duration.ofMillis(50));

        RedpandaMessageBrokerSubscriber subscriber = new RedpandaMessageBrokerSubscriber(
                kafkaProperties,
                null,
                dltTemplate,
                redpandaProperties,
                Clock.systemUTC(),
                true
        );

        BlockingQueue<BrokerInboundMessage> delivered = new LinkedBlockingQueue<>();
        AtomicReference<String> capturedTraceId = new AtomicReference<>();
        AtomicInteger failureAttempts = new AtomicInteger(0);

        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.competing(
                EVENTS_TOPIC,
                GROUP_ID,
                1,
                Duration.ofDays(1),
                BrokerMessageFilter.acceptAll()
        );
        BrokerSubscription subscription = subscriber.subscribe(request, message -> {
            if ("roundtrip.fail".equals(message.eventType())) {
                failureAttempts.incrementAndGet();
                throw new IllegalStateException("Simulated transient error");
            }
            capturedTraceId.set(TraceContext.current());
            delivered.add(message);
        });

        try {
            UUID okId = UUID.randomUUID();
            BrokerOutboundMessage okMessage = new BrokerOutboundMessage(
                    okId,
                    "roundtrip.ok",
                    1,
                    "agg-1",
                    Instant.now(),
                    "trace-embedded-1",
                    BrokerHeaders.JSON_CONTENT_TYPE,
                    Map.of(BrokerHeaders.TARGET_RECIPIENT_ID, "user-1"),
                    "{\"status\":\"ok\"}"
            );
            publisher.publish(okMessage);

            BrokerInboundMessage received = delivered.poll(10, TimeUnit.SECONDS);
            assertThat(received).isNotNull();
            assertThat(received.messageId()).isEqualTo(okId);
            assertThat(received.payload()).isEqualTo("{\"status\":\"ok\"}");
            assertThat(received.headers().get(BrokerHeaders.TARGET_RECIPIENT_ID)).isEqualTo("user-1");
            assertThat(capturedTraceId.get()).isEqualTo("trace-embedded-1");

            UUID failId = UUID.randomUUID();
            BrokerOutboundMessage failMessage = new BrokerOutboundMessage(
                    failId,
                    "roundtrip.fail",
                    1,
                    "agg-2",
                    Instant.now(),
                    "trace-embedded-2",
                    "{\"status\":\"fail\"}"
            );
            publisher.publish(failMessage);

            Map<String, Object> dltConsumerProps = KafkaTestUtils.consumerProps("dlt-verifier", "true", broker);
            dltConsumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            DefaultKafkaConsumerFactory<String, byte[]> dltConsumerFactory = new DefaultKafkaConsumerFactory<>(
                    dltConsumerProps,
                    new StringDeserializer(),
                    new ByteArrayDeserializer()
            );
            try (Consumer<String, byte[]> dltConsumer = dltConsumerFactory.createConsumer()) {
                broker.consumeFromAnEmbeddedTopic(dltConsumer, DLT_TOPIC);
                ConsumerRecord<String, byte[]> dltRecord = KafkaTestUtils.getSingleRecord(
                        dltConsumer,
                        DLT_TOPIC,
                        Duration.ofSeconds(10)
                );
                assertThat(failureAttempts.get()).isEqualTo(2);
                Header groupHeader = dltRecord.headers().lastHeader(RedpandaDeadLetterHeaders.FAILED_CONSUMER_GROUP);
                Header classHeader = dltRecord.headers().lastHeader(RedpandaDeadLetterHeaders.FAILURE_CLASSIFICATION);
                assertThat(new String(groupHeader.value(), StandardCharsets.UTF_8)).isEqualTo(GROUP_ID);
                assertThat(new String(classHeader.value(), StandardCharsets.UTF_8)).isEqualTo("RETRY_EXHAUSTED");
            }
        } finally {
            subscription.unsubscribe();
            subscriber.destroy();
            stringProducerFactory.destroy();
            dltProducerFactory.destroy();
        }
    }
}
