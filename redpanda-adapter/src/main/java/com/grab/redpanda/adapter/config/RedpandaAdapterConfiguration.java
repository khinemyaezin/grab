package com.grab.redpanda.adapter.config;

import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.consumer.MessageBrokerSubscriber;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.consumer.ConfiguredBrokerMessageFilter;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerErrorHandlerFactory;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.redpanda.adapter.consumer.RedpandaMessageBrokerSubscriber;
import com.grab.redpanda.adapter.publisher.KafkaTemplateRedpandaPublisher;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@AutoConfiguration(after = KafkaAutoConfiguration.class)
@EnableConfigurationProperties({RedpandaProperties.class, KafkaProperties.class})
@ConditionalOnProperty(prefix = "redpanda", name = "enabled", havingValue = "true")
public class RedpandaAdapterConfiguration {

    @Bean("redpandaDeadLetterProducerFactory")
    @ConditionalOnMissingBean(name = "redpandaDeadLetterProducerFactory")
    ProducerFactory<String, byte[]> redpandaDeadLetterProducerFactory(
            KafkaProperties kafkaProperties,
            ObjectProvider<SslBundles> sslBundlesProvider
    ) {
        SslBundles sslBundles = sslBundlesProvider.getIfAvailable();
        Map<String, Object> configs = kafkaProperties.buildProducerProperties(sslBundles);
        configs.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configs.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        configs.putIfAbsent(ProducerConfig.ACKS_CONFIG, "all");
        configs.putIfAbsent(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        return new DefaultKafkaProducerFactory<>(configs);
    }

    @Bean("redpandaDeadLetterKafkaTemplate")
    @ConditionalOnMissingBean(name = "redpandaDeadLetterKafkaTemplate")
    KafkaTemplate<String, byte[]> redpandaDeadLetterKafkaTemplate(
            @Qualifier("redpandaDeadLetterProducerFactory") ProducerFactory<String, byte[]> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    @ConditionalOnMissingBean(MessageBrokerSubscriber.class)
    MessageBrokerSubscriber redpandaMessageBrokerSubscriber(
            KafkaProperties kafkaProperties,
            ObjectProvider<SslBundles> sslBundlesProvider,
            @Qualifier("redpandaDeadLetterKafkaTemplate") KafkaTemplate<String, byte[]> deadLetterTemplate,
            RedpandaProperties properties
    ) {
        SslBundles sslBundles = sslBundlesProvider.getIfAvailable();
        Clock clock = Clock.systemUTC();
        return new RedpandaMessageBrokerSubscriber(
                kafkaProperties,
                sslBundles,
                deadLetterTemplate,
                properties,
                clock
        );
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "redpanda.producer", name = "enabled", havingValue = "true", matchIfMissing = true)
    static class ProducerConfiguration {

        @Bean("redpandaStringProducerFactory")
        @ConditionalOnMissingBean(name = "redpandaStringProducerFactory")
        ProducerFactory<String, String> redpandaStringProducerFactory(
                KafkaProperties kafkaProperties,
                ObjectProvider<SslBundles> sslBundlesProvider
        ) {
            SslBundles sslBundles = sslBundlesProvider.getIfAvailable();
            Map<String, Object> configs = kafkaProperties.buildProducerProperties(sslBundles);
            configs.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
            configs.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
            configs.putIfAbsent(ProducerConfig.ACKS_CONFIG, "all");
            configs.putIfAbsent(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
            return new DefaultKafkaProducerFactory<>(configs);
        }

        @Bean("redpandaKafkaTemplate")
        @ConditionalOnMissingBean(name = "redpandaKafkaTemplate")
        KafkaTemplate<String, String> redpandaKafkaTemplate(
                @Qualifier("redpandaStringProducerFactory") ProducerFactory<String, String> producerFactory
        ) {
            return new KafkaTemplate<>(producerFactory);
        }

        @Bean
        @ConditionalOnMissingBean(MessageBrokerPublisher.class)
        MessageBrokerPublisher redpandaPublisher(
                @Qualifier("redpandaKafkaTemplate") KafkaTemplate<String, String> kafkaTemplate,
                RedpandaProperties properties
        ) {
            String topic = properties.getTopic();
            RedpandaProperties.ProducerProperties producer = properties.getProducer();
            Duration sendTimeout = producer.getSendTimeout();
            return new KafkaTemplateRedpandaPublisher(kafkaTemplate, topic, sendTimeout);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "redpanda.consumer", name = "enabled", havingValue = "true", matchIfMissing = true)
    @ConditionalOnBean(BrokerMessageHandler.class)
    static class ConsumerConfiguration {

        @Bean("redpandaConsumerFactory")
        @ConditionalOnMissingBean(name = "redpandaConsumerFactory")
        ConsumerFactory<String, byte[]> redpandaConsumerFactory(
                KafkaProperties kafkaProperties,
                ObjectProvider<SslBundles> sslBundlesProvider,
                RedpandaProperties properties
        ) {
            SslBundles sslBundles = sslBundlesProvider.getIfAvailable();
            Map<String, Object> configs = kafkaProperties.buildConsumerProperties(sslBundles);
            String groupId = resolveGroupId(properties, kafkaProperties);
            configs.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
            configs.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
            configs.putIfAbsent(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            configs.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
            configs.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
            return new DefaultKafkaConsumerFactory<>(configs);
        }

        @Bean
        @ConditionalOnMissingBean(BrokerMessageFilter.class)
        BrokerMessageFilter redpandaMessageFilter(RedpandaProperties properties) {
            RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
            List<String> subscribedEvents = consumer.getSubscribedEvents();
            List<String> ignoredEvents = consumer.getIgnoredEvents();
            return new ConfiguredBrokerMessageFilter(subscribedEvents, ignoredEvents);
        }

        @Bean
        @ConditionalOnMissingBean(InboundMessageReader.class)
        InboundMessageReader redpandaInboundMessageReader(RedpandaProperties properties) {
            RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
            Duration replayWindow = consumer.getReplayWindow();
            Clock clock = Clock.systemUTC();
            return new InboundMessageReader(replayWindow, clock);
        }

        @Bean("redpandaConsumerErrorHandler")
        @ConditionalOnMissingBean(name = "redpandaConsumerErrorHandler")
        DefaultErrorHandler redpandaConsumerErrorHandler(
                @Qualifier("redpandaDeadLetterKafkaTemplate") KafkaTemplate<String, byte[]> deadLetterKafkaTemplate,
                RedpandaProperties properties,
                KafkaProperties kafkaProperties
        ) {
            resolveTopic(properties);
            String groupId = resolveGroupId(properties, kafkaProperties);
            String deadLetterTopic = properties.resolvedDeadLetterTopic(groupId);
            RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
            RedpandaProperties.ProducerProperties producer = properties.getProducer();
            int retryAttempts = consumer.getRetryAttempts();
            Duration retryBackoff = consumer.getRetryBackoff();
            Duration sendTimeout = producer.getSendTimeout();
            return RedpandaConsumerErrorHandlerFactory.create(
                    deadLetterKafkaTemplate,
                    deadLetterTopic,
                    groupId,
                    retryAttempts,
                    retryBackoff,
                    sendTimeout
            );
        }

        @Bean
        @ConditionalOnMissingBean(RedpandaConsumerListener.class)
        RedpandaConsumerListener redpandaConsumerListener(
                InboundMessageReader messageReader,
                BrokerMessageFilter messageFilter,
                BrokerMessageHandler messageHandler
        ) {
            return new RedpandaConsumerListener(messageReader, messageFilter, messageHandler);
        }

        @Bean("redpandaEventListenerContainer")
        @ConditionalOnMissingBean(name = "redpandaEventListenerContainer")
        ConcurrentMessageListenerContainer<String, byte[]> redpandaEventListenerContainer(
                @Qualifier("redpandaConsumerFactory") ConsumerFactory<String, byte[]> consumerFactory,
                RedpandaConsumerListener listener,
                @Qualifier("redpandaConsumerErrorHandler") DefaultErrorHandler errorHandler,
                RedpandaProperties properties,
                KafkaProperties kafkaProperties
        ) {
            String topic = resolveTopic(properties);
            RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
            String groupId = resolveGroupId(properties, kafkaProperties);
            int concurrency = consumer.getConcurrency();
            boolean autoStartup = consumer.isAutoStartup();

            ContainerProperties containerProperties = new ContainerProperties(topic);
            containerProperties.setGroupId(groupId);
            containerProperties.setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
            containerProperties.setMissingTopicsFatal(false);
            containerProperties.setMessageListener(listener);

            ConcurrentMessageListenerContainer<String, byte[]> container =
                    new ConcurrentMessageListenerContainer<>(consumerFactory, containerProperties);
            container.setConcurrency(concurrency);
            container.setCommonErrorHandler(errorHandler);
            container.setAutoStartup(autoStartup);
            return container;
        }
    }

    private static String resolveTopic(RedpandaProperties properties) {
        String configuredTopic = properties.getTopic();
        if (configuredTopic != null && !configuredTopic.isBlank()) {
            return configuredTopic.trim();
        }
        throw new IllegalStateException("Redpanda requires redpanda.topic");
    }

    private static String resolveGroupId(RedpandaProperties properties, KafkaProperties kafkaProperties) {
        RedpandaProperties.ConsumerProperties redpandaConsumer = properties.getConsumer();
        String configuredGroupId = redpandaConsumer.getGroupId();
        if (configuredGroupId != null && !configuredGroupId.isBlank()) {
            return configuredGroupId.trim();
        }
        KafkaProperties.Consumer springConsumer = kafkaProperties.getConsumer();
        String springGroupId = springConsumer.getGroupId();
        if (springGroupId != null && !springGroupId.isBlank()) {
            return springGroupId.trim();
        }
        throw new IllegalStateException(
                "Redpanda consumer requires redpanda.consumer.group-id or spring.kafka.consumer.group-id"
        );
    }
}
