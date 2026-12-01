package com.grab.redpanda.adapter.config;

import com.grab.redpanda.adapter.consumer.ConfiguredRedpandaMessageFilter;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerErrorHandlerFactory;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.redpanda.adapter.consumer.RedpandaMessageFilter;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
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

@Configuration(proxyBeanMethods = false)
@Conditional(RedpandaConsumerCondition.class)
public class RedpandaConsumerConfiguration {

    @Bean("redpandaConsumerFactory")
    @ConditionalOnMissingBean(name = "redpandaConsumerFactory")
    public ConsumerFactory<String, byte[]> redpandaConsumerFactory(RedpandaProperties properties) {
        Map<String, Object> configs = RedpandaKafkaClientPropertiesMapper.consumerConfigs(properties);
        return new DefaultKafkaConsumerFactory<>(configs);
    }

    @Bean("redpandaDeadLetterProducerFactory")
    @ConditionalOnMissingBean(name = "redpandaDeadLetterProducerFactory")
    public ProducerFactory<String, byte[]> redpandaDeadLetterProducerFactory(RedpandaProperties properties) {
        Map<String, Object> configs = RedpandaKafkaClientPropertiesMapper.bytesProducerConfigs(properties);
        return new DefaultKafkaProducerFactory<>(configs);
    }

    @Bean("redpandaDeadLetterKafkaTemplate")
    @ConditionalOnMissingBean(name = "redpandaDeadLetterKafkaTemplate")
    public KafkaTemplate<String, byte[]> redpandaDeadLetterKafkaTemplate(
            @Qualifier("redpandaDeadLetterProducerFactory") ProducerFactory<String, byte[]> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    @ConditionalOnMissingBean(RedpandaMessageFilter.class)
    public RedpandaMessageFilter redpandaMessageFilter(RedpandaProperties properties) {
        RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
        List<String> subscribedEvents = consumer.getSubscribedEvents();
        List<String> ignoredEvents = consumer.getIgnoredEvents();
        return new ConfiguredRedpandaMessageFilter(subscribedEvents, ignoredEvents);
    }

    @Bean
    @ConditionalOnMissingBean(InboundMessageReader.class)
    public InboundMessageReader redpandaInboundMessageReader(RedpandaProperties properties) {
        RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
        Duration replayWindow = consumer.getReplayWindow();
        Clock clock = Clock.systemUTC();
        return new InboundMessageReader(replayWindow, clock);
    }

    @Bean("redpandaConsumerErrorHandler")
    @ConditionalOnMissingBean(name = "redpandaConsumerErrorHandler")
    public DefaultErrorHandler redpandaConsumerErrorHandler(
            @Qualifier("redpandaDeadLetterKafkaTemplate") KafkaTemplate<String, byte[]> deadLetterKafkaTemplate,
            RedpandaProperties properties
    ) {
        String deadLetterTopic = properties.resolvedDeadLetterTopic();
        RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
        RedpandaProperties.ProducerProperties producer = properties.getProducer();
        String groupId = consumer.getGroupId();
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
    @ConditionalOnBean(RedpandaMessageHandler.class)
    @ConditionalOnMissingBean(RedpandaConsumerListener.class)
    public RedpandaConsumerListener redpandaConsumerListener(
            InboundMessageReader messageReader,
            RedpandaMessageFilter messageFilter,
            RedpandaMessageHandler messageHandler
    ) {
        return new RedpandaConsumerListener(messageReader, messageFilter, messageHandler);
    }

    @Bean("redpandaEventListenerContainer")
    @ConditionalOnBean(RedpandaConsumerListener.class)
    public ConcurrentMessageListenerContainer<String, byte[]> redpandaEventListenerContainer(
            @Qualifier("redpandaConsumerFactory") ConsumerFactory<String, byte[]> consumerFactory,
            RedpandaConsumerListener listener,
            @Qualifier("redpandaConsumerErrorHandler") DefaultErrorHandler errorHandler,
            RedpandaProperties properties
    ) {
        String topic = properties.getTopic();
        RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
        String groupId = consumer.getGroupId();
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
