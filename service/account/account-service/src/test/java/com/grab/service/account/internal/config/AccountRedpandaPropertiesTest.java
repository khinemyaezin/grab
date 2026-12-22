package com.grab.service.account.internal.config;

import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.config.RedpandaProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AccountRedpandaPropertiesTest {

    private final ApplicationContextRunner contextRunner = createContextRunner();

    @Test
    void loadsAccountYamlDefaultsWithRedpandaDisabled() {
        contextRunner.run(context -> {
            Throwable startupFailure = context.getStartupFailure();
            assertThat(startupFailure).isNull();

            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            assertThat(dispatcher).isInstanceOf(InProcessOutboxEventDispatcher.class);

            boolean hasProperties = context.containsBean("redpanda-com.grab.redpanda.adapter.config.RedpandaProperties");
            assertThat(hasProperties).isFalse();
            assertThat(context).doesNotHaveBean(RedpandaProperties.class);
            assertThat(context).doesNotHaveBean(MessageBrokerPublisher.class);
            assertThat(context).doesNotHaveBean(ConcurrentMessageListenerContainer.class);
        });
    }

    @Test
    void bindsAccountYamlRedpandaAndKafkaDefaultsWhenEnabled() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNull();

                    OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(dispatcher).isInstanceOf(ContractRoutingOutboxEventDispatcher.class);

                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    String topic = properties.getTopic();
                    assertThat(topic).isEqualTo("grab.events.v1");

                    RedpandaProperties.ProducerProperties producer = properties.getProducer();
                    boolean producerEnabled = producer.isEnabled();
                    Duration sendTimeout = producer.getSendTimeout();
                    assertThat(producerEnabled).isTrue();
                    assertThat(sendTimeout).isEqualTo(Duration.ofSeconds(10));

                    RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
                    boolean consumerEnabled = consumer.isEnabled();
                    boolean autoStartup = consumer.isAutoStartup();
                    String groupId = consumer.getGroupId();
                    int concurrency = consumer.getConcurrency();
                    int retryAttempts = consumer.getRetryAttempts();
                    Duration retryBackoff = consumer.getRetryBackoff();
                    Duration replayWindow = consumer.getReplayWindow();
                    List<String> ignoredEvents = consumer.getIgnoredEvents();
                    String resolvedDlt = properties.resolvedDeadLetterTopic(groupId);

                    assertThat(consumerEnabled).isTrue();
                    assertThat(autoStartup).isFalse();
                    assertThat(groupId).isEqualTo("grab.account.events.v1");
                    assertThat(concurrency).isEqualTo(1);
                    assertThat(retryAttempts).isEqualTo(3);
                    assertThat(retryBackoff).isEqualTo(Duration.ofSeconds(2));
                    assertThat(replayWindow).isEqualTo(Duration.ofDays(7));
                    assertThat(ignoredEvents).isEmpty();
                    assertThat(resolvedDlt).isEqualTo("grab.events.v1.grab.account.events.v1.dlt");

                    KafkaProperties kafkaProperties = context.getBean(KafkaProperties.class);
                    KafkaProperties.Producer kafkaProducer = kafkaProperties.getProducer();
                    String acks = kafkaProducer.getAcks();
                    String producerClientId = kafkaProducer.getClientId();
                    assertThat(acks).isEqualTo("all");
                    assertThat(producerClientId).isEqualTo("account-service-producer");

                    KafkaProperties.Consumer kafkaConsumer = kafkaProperties.getConsumer();
                    String consumerClientId = kafkaConsumer.getClientId();
                    assertThat(consumerClientId).isEqualTo("account-service-consumer");
                });
    }

    @Test
    void subscribedEventsInAccountYamlMatchRegisteredContracts() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
                    List<String> subscribedEvents = consumer.getSubscribedEvents();

                    List<String> expectedWireTypes = List.of(
                            AccountRedpandaEventContractsConfig.IDENTITY_SECURITY_MANIFEST_DECLARED,
                            AccountRedpandaEventContractsConfig.MERCHANT_SECURITY_MANIFEST_DECLARED,
                            AccountRedpandaEventContractsConfig.MERCHANT_APPROVED,
                            AccountRedpandaEventContractsConfig.MERCHANT_SUSPENDED,
                            AccountRedpandaEventContractsConfig.MERCHANT_CLOSED,
                            AccountRedpandaEventContractsConfig.STOREFRONT_CREATED,
                            AccountRedpandaEventContractsConfig.STOREFRONT_ACTIVATED,
                            AccountRedpandaEventContractsConfig.STOREFRONT_BRANDING_UPDATED,
                            AccountRedpandaEventContractsConfig.STOREFRONT_DEACTIVATED,
                            AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED,
                            AccountRedpandaEventContractsConfig.INVENTORY_SECURITY_MANIFEST_DECLARED,
                            AccountRedpandaEventContractsConfig.INVENTORY_LOCATION_DISPLAY_CHANGED,
                            AccountRedpandaEventContractsConfig.SALES_CHANNEL_SECURITY_MANIFEST_DECLARED,
                            AccountRedpandaEventContractsConfig.MERCHANT_WEBSITE_CHANNEL_CREATED,
                            AccountRedpandaEventContractsConfig.MERCHANT_WEBSITE_CHANNEL_ENABLED
                    );
                    assertThat(subscribedEvents).containsExactlyInAnyOrderElementsOf(expectedWireTypes);

                    RedpandaEventContractRegistry registry = context.getBean(RedpandaEventContractRegistry.class);
                    for (String wireType : subscribedEvents) {
                        Optional<RedpandaEventContract<?>> contract = registry.findByWireType(wireType, 1);
                        assertThat(contract).isPresent();
                    }
                });
    }

    @Test
    void failsStartupWhenEnabledWithBlankTopicInAccountYaml() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNotNull();
                });
    }

    @Test
    void fallsBackToSpringKafkaGroupIdAndRejectsMissingGroupId() {
        BrokerMessageHandler mockHandler = Mockito.mock(BrokerMessageHandler.class);

        contextRunner
                .withBean(BrokerMessageHandler.class, () -> mockHandler)
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.group-id=",
                        "spring.kafka.consumer.group-id=grab.account.fallback.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNull();

                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    String resolvedDlt = properties.resolvedDeadLetterTopic("grab.account.fallback.v1");
                    assertThat(resolvedDlt).isEqualTo("grab.events.v1.grab.account.fallback.v1.dlt");
                });

        contextRunner
                .withBean(BrokerMessageHandler.class, () -> mockHandler)
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.group-id=",
                        "spring.kafka.consumer.group-id=",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNotNull();
                });
    }

    @Test
    void appliesCustomConsumerAndProducerOverridesOverAccountYaml() {
        ConcurrentMessageListenerContainer<?, ?> ignored = Mockito.mock(ConcurrentMessageListenerContainer.class);
        assertThat(ignored).isNotNull();

        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.custom.v2",
                        "redpanda.consumer.auto-startup=false",
                        "redpanda.consumer.group-id=grab.custom.group.v2",
                        "redpanda.consumer.dead-letter-topic=grab.custom.dlt",
                        "redpanda.consumer.concurrency=3",
                        "redpanda.consumer.retry-attempts=5",
                        "redpanda.consumer.retry-backoff=500ms",
                        "redpanda.consumer.replay-window=2d",
                        "redpanda.consumer.ignored-events=account.customer.registered,account.merchant.approved",
                        "redpanda.producer.send-timeout=15s"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNull();

                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    RedpandaProperties.ProducerProperties producer = properties.getProducer();
                    RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();

                    Duration sendTimeout = producer.getSendTimeout();
                    String deadLetterTopic = consumer.getDeadLetterTopic();
                    String resolvedDlt = properties.resolvedDeadLetterTopic("grab.custom.group.v2");
                    int concurrency = consumer.getConcurrency();
                    int retryAttempts = consumer.getRetryAttempts();
                    Duration retryBackoff = consumer.getRetryBackoff();
                    Duration replayWindow = consumer.getReplayWindow();
                    List<String> ignoredEvents = consumer.getIgnoredEvents();

                    assertThat(sendTimeout).isEqualTo(Duration.ofSeconds(15));
                    assertThat(deadLetterTopic).isEqualTo("grab.custom.dlt");
                    assertThat(resolvedDlt).isEqualTo("grab.custom.dlt");
                    assertThat(concurrency).isEqualTo(3);
                    assertThat(retryAttempts).isEqualTo(5);
                    assertThat(retryBackoff).isEqualTo(Duration.ofMillis(500));
                    assertThat(replayWindow).isEqualTo(Duration.ofDays(2));
                    assertThat(ignoredEvents).containsExactly(
                            "account.customer.registered",
                            "account.merchant.approved"
                    );
                });
    }

    private static ApplicationContextRunner createContextRunner() {
        ConfigDataApplicationContextInitializer configInitializer = new ConfigDataApplicationContextInitializer();
        AutoConfigurations autoConfigurations = AutoConfigurations.of(
                OutboxRedpandaAutoConfiguration.class,
                RedpandaAdapterConfiguration.class
        );
        return new ApplicationContextRunner()
                .withInitializer(configInitializer)
                .withUserConfiguration(
                        ServiceSharedConfiguration.class,
                        AccountRedpandaEventContractsConfig.class
                )
                .withConfiguration(autoConfigurations);
    }
}
