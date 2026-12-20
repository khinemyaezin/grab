package com.grab.redpanda.adapter.consumer;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.messaging.consumer.BrokerDeliveryMode;
import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.consumer.BrokerSubscription;
import com.grab.framework.messaging.consumer.BrokerSubscriptionRequest;
import com.grab.framework.messaging.consumer.MessageBrokerSubscriber;
import com.grab.redpanda.adapter.config.RedpandaProperties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RedpandaMessageBrokerSubscriber implements MessageBrokerSubscriber, DisposableBean {

    private static final Logger log = Loggers.getLogger(RedpandaMessageBrokerSubscriber.class);

    private final KafkaProperties kafkaProperties;
    private final SslBundles sslBundles;
    private final KafkaOperations<String, byte[]> deadLetterKafkaOperations;
    private final RedpandaProperties redpandaProperties;
    private final Clock clock;
    private final boolean autoStartContainers;
    private final AtomicBoolean destroyed = new AtomicBoolean(false);
    private final CopyOnWriteArrayList<ContainerBrokerSubscription> activeSubscriptions =
            new CopyOnWriteArrayList<>();

    public RedpandaMessageBrokerSubscriber(
            KafkaProperties kafkaProperties,
            SslBundles sslBundles,
            KafkaOperations<String, byte[]> deadLetterKafkaOperations,
            RedpandaProperties redpandaProperties,
            Clock clock
    ) {
        this(kafkaProperties, sslBundles, deadLetterKafkaOperations, redpandaProperties, clock, true);
    }

    public RedpandaMessageBrokerSubscriber(
            KafkaProperties kafkaProperties,
            SslBundles sslBundles,
            KafkaOperations<String, byte[]> deadLetterKafkaOperations,
            RedpandaProperties redpandaProperties,
            Clock clock,
            boolean autoStartContainers
    ) {
        this.kafkaProperties = Objects.requireNonNull(kafkaProperties, "kafkaProperties is required");
        this.sslBundles = sslBundles;
        this.deadLetterKafkaOperations = deadLetterKafkaOperations;
        this.redpandaProperties = Objects.requireNonNull(redpandaProperties, "redpandaProperties is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
        this.autoStartContainers = autoStartContainers;
    }

    @Override
    public BrokerSubscription subscribe(BrokerSubscriptionRequest request, BrokerMessageHandler handler) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(handler, "handler is required");
        if (destroyed.get()) {
            throw new IllegalStateException("RedpandaMessageBrokerSubscriber has been destroyed");
        }

        ConcurrentMessageListenerContainer<String, byte[]> container = buildContainer(request, handler);
        ContainerBrokerSubscription subscription = new ContainerBrokerSubscription(
                container,
                activeSubscriptions,
                autoStartContainers
        );
        activeSubscriptions.add(subscription);
        if (destroyed.get()) {
            subscription.unsubscribe();
            throw new IllegalStateException("RedpandaMessageBrokerSubscriber has been destroyed");
        }
        if (autoStartContainers) {
            try {
                container.start();
            } catch (RuntimeException exception) {
                subscription.unsubscribe();
                throw exception;
            }
        }
        return subscription;
    }

    ConcurrentMessageListenerContainer<String, byte[]> buildContainer(
            BrokerSubscriptionRequest request,
            BrokerMessageHandler handler
    ) {
        String topic = request.topic();
        BrokerDeliveryMode deliveryMode = request.deliveryMode();
        String effectiveGroupId = resolveEffectiveGroupId(request);
        ConsumerFactory<String, byte[]> consumerFactory = buildConsumerFactory(effectiveGroupId, deliveryMode);

        Duration replayWindow = request.replayWindow();
        InboundMessageReader reader = new InboundMessageReader(replayWindow, clock);
        BrokerMessageFilter filter = request.filter();
        boolean commitOffsets = deliveryMode == BrokerDeliveryMode.COMPETING;
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, handler, commitOffsets);
        String configuredDeadLetterTopic = request.deadLetterTopic();
        CommonErrorHandler errorHandler = buildErrorHandler(
                topic,
                effectiveGroupId,
                configuredDeadLetterTopic,
                deliveryMode
        );

        ContainerProperties containerProperties = new ContainerProperties(topic);
        containerProperties.setGroupId(effectiveGroupId);
        ContainerProperties.AckMode ackMode = commitOffsets
                ? ContainerProperties.AckMode.MANUAL_IMMEDIATE
                : ContainerProperties.AckMode.MANUAL;
        containerProperties.setAckMode(ackMode);
        containerProperties.setMissingTopicsFatal(false);
        containerProperties.setMessageListener(listener);

        ConcurrentMessageListenerContainer<String, byte[]> container =
                new ConcurrentMessageListenerContainer<>(consumerFactory, containerProperties);
        int concurrency = request.concurrency();
        container.setConcurrency(concurrency);
        container.setCommonErrorHandler(errorHandler);
        container.setBeanName("redpanda-subscriber-" + effectiveGroupId);
        return container;
    }

    int activeContainerCount() {
        return activeSubscriptions.size();
    }

    @Override
    public void destroy() {
        destroyed.set(true);
        for (ContainerBrokerSubscription subscription : activeSubscriptions) {
            try {
                subscription.unsubscribe();
            } catch (RuntimeException exception) {
                log.warn("Failed to stop Redpanda subscriber container cleanly", exception);
            }
        }
        activeSubscriptions.clear();
    }

    private String resolveEffectiveGroupId(BrokerSubscriptionRequest request) {
        String configuredGroupId = request.groupId();
        BrokerDeliveryMode deliveryMode = request.deliveryMode();
        if (deliveryMode == BrokerDeliveryMode.BROADCAST) {
            UUID instanceId = UUID.randomUUID();
            return configuredGroupId + "." + instanceId;
        }
        return configuredGroupId;
    }

    ConsumerFactory<String, byte[]> buildConsumerFactory(
            String effectiveGroupId,
            BrokerDeliveryMode deliveryMode
    ) {
        Map<String, Object> configs = kafkaProperties.buildConsumerProperties(sslBundles);
        configs.put(ConsumerConfig.GROUP_ID_CONFIG, effectiveGroupId);
        configs.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        String offsetReset = deliveryMode == BrokerDeliveryMode.BROADCAST ? "latest" : "earliest";
        configs.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, offsetReset);
        configs.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configs.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(configs);
    }

    private CommonErrorHandler buildErrorHandler(
            String topic,
            String effectiveGroupId,
            String configuredDeadLetterTopic,
            BrokerDeliveryMode deliveryMode
    ) {
        if (deliveryMode == BrokerDeliveryMode.BROADCAST) {
            return RedpandaConsumerErrorHandlerFactory.createBroadcastErrorHandler();
        }
        if (deadLetterKafkaOperations == null) {
            throw new IllegalStateException(
                    "Dead-letter KafkaOperations is required for COMPETING Redpanda subscriptions"
            );
        }
        String deadLetterTopic = resolveDeadLetterTopic(topic, effectiveGroupId, configuredDeadLetterTopic);
        RedpandaProperties.ConsumerProperties consumerProps = redpandaProperties.getConsumer();
        RedpandaProperties.ProducerProperties producerProps = redpandaProperties.getProducer();
        int retryAttempts = consumerProps.getRetryAttempts();
        Duration retryBackoff = consumerProps.getRetryBackoff();
        Duration sendTimeout = producerProps.getSendTimeout();
        return RedpandaConsumerErrorHandlerFactory.create(
                deadLetterKafkaOperations,
                deadLetterTopic,
                effectiveGroupId,
                retryAttempts,
                retryBackoff,
                sendTimeout
        );
    }

    private static String resolveDeadLetterTopic(
            String topic,
            String effectiveGroupId,
            String configuredDeadLetterTopic
    ) {
        if (configuredDeadLetterTopic != null && !configuredDeadLetterTopic.isBlank()) {
            return configuredDeadLetterTopic.trim();
        }
        return topic + "." + effectiveGroupId + ".dlt";
    }

    private static final class ContainerBrokerSubscription implements BrokerSubscription {

        private final ConcurrentMessageListenerContainer<String, byte[]> container;
        private final CopyOnWriteArrayList<ContainerBrokerSubscription> registry;
        private final boolean checkRunningState;
        private final AtomicBoolean active = new AtomicBoolean(true);

        private ContainerBrokerSubscription(
                ConcurrentMessageListenerContainer<String, byte[]> container,
                CopyOnWriteArrayList<ContainerBrokerSubscription> registry,
                boolean checkRunningState
        ) {
            this.container = container;
            this.registry = registry;
            this.checkRunningState = checkRunningState;
        }

        @Override
        public boolean isActive() {
            if (!active.get()) {
                return false;
            }
            if (!checkRunningState) {
                return true;
            }
            return container.isRunning();
        }

        @Override
        public void unsubscribe() {
            boolean transitioned = active.compareAndSet(true, false);
            if (!transitioned) {
                return;
            }
            registry.remove(this);
            container.stop();
        }
    }
}
