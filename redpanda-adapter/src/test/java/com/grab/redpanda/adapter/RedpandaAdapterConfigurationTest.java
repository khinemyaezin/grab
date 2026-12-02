package com.grab.redpanda.adapter;

import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.config.RedpandaProperties;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.redpanda.adapter.publisher.RedpandaPublisher;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RedpandaAdapterConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RedpandaAdapterConfiguration.class));

    @Test
    void remainsInactiveWhenDisabled() {
        contextRunner
                .withPropertyValues("redpanda.enabled=false")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(RedpandaProperties.class);
                    assertThat(context).doesNotHaveBean(RedpandaPublisher.class);
                    assertThat(context).doesNotHaveBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void activatesProducerWithoutConsumerWhenHandlerIsAbsent() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.group-id=grab.notifications.v1"
                )
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    assertThat(properties.getTopic()).isEqualTo("grab.events.v1");
                    assertThat(context).hasSingleBean(RedpandaPublisher.class);
                    assertThat(context).doesNotHaveBean(RedpandaMessageHandler.class);
                    assertThat(context).doesNotHaveBean(ConsumerFactory.class);
                    assertThat(context).doesNotHaveBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void activatesProducerAndConsumerWhenCustomHandlerAndGroupIdArePresent() {
        RedpandaMessageHandler handler = message -> {};
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.enabled=true",
                        "redpanda.consumer.auto-startup=false",
                        "redpanda.consumer.group-id=grab.channel.events.v1",
                        "redpanda.consumer.subscribed-events=merchandising.catalog.product-published-to-channel,security.manifest.declared",
                        "redpanda.consumer.ignored-events=account.customer.registered",
                        "redpanda.producer.send-timeout=5s"
                )
                .withBean(RedpandaMessageHandler.class, () -> handler)
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
                    RedpandaProperties.ProducerProperties producer = properties.getProducer();
                    ConcurrentMessageListenerContainer<?, ?> container =
                            context.getBean(ConcurrentMessageListenerContainer.class);
                    ConsumerFactory<?, ?> consumerFactory =
                            context.getBean("redpandaConsumerFactory", ConsumerFactory.class);
                    ProducerFactory<?, ?> producerFactory =
                            context.getBean("redpandaStringProducerFactory", ProducerFactory.class);

                    Map<String, Object> consumerProps = consumerFactory.getConfigurationProperties();
                    Map<String, Object> producerProps = producerFactory.getConfigurationProperties();

                    assertThat(properties.getTopic()).isEqualTo("grab.events.v1");
                    assertThat(properties.resolvedDeadLetterTopic("grab.channel.events.v1"))
                            .isEqualTo("grab.events.v1.grab.channel.events.v1.dlt");
                    assertThat(consumer.getGroupId()).isEqualTo("grab.channel.events.v1");
                    assertThat(consumer.isAutoStartup()).isFalse();
                    assertThat(consumer.getSubscribedEvents()).containsExactly(
                            "merchandising.catalog.product-published-to-channel",
                            "security.manifest.declared"
                    );
                    assertThat(consumer.getIgnoredEvents()).containsExactly("account.customer.registered");
                    assertThat(producer.getSendTimeout()).hasSeconds(5);
                    assertThat(consumerProps.get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG))
                            .isEqualTo(List.of("localhost:19092"));
                    assertThat(consumerProps.get(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG)).isEqualTo(false);
                    assertThat(producerProps.get(ProducerConfig.ACKS_CONFIG)).isEqualTo("all");
                    assertThat(producerProps.get(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG)).isEqualTo(true);
                    assertThat(context).hasSingleBean(RedpandaPublisher.class);
                    assertThat(container).isNotNull();
                    assertThat(container.isAutoStartup()).isFalse();
                });
    }

    @Test
    void delegatesSecurityAndGroupIdFallbackToSpringKafkaProperties() {
        RedpandaMessageHandler handler = message -> {};
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "spring.kafka.bootstrap-servers=redpanda:9092",
                        "spring.kafka.security.protocol=SASL_SSL",
                        "spring.kafka.properties.sasl.mechanism=SCRAM-SHA-256",
                        "spring.kafka.consumer.group-id=grab.account.events.v1",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.dead-letter-topic=grab.events.custom.dlt",
                        "redpanda.consumer.auto-startup=false"
                )
                .withBean(RedpandaMessageHandler.class, () -> handler)
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    ConsumerFactory<?, ?> consumerFactory =
                            context.getBean("redpandaConsumerFactory", ConsumerFactory.class);
                    Map<String, Object> consumerProps = consumerFactory.getConfigurationProperties();

                    assertThat(properties.resolvedDeadLetterTopic("grab.account.events.v1"))
                            .isEqualTo("grab.events.custom.dlt");
                    assertThat(consumerProps.get(ConsumerConfig.GROUP_ID_CONFIG)).isEqualTo("grab.account.events.v1");
                    assertThat(consumerProps.get(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG)).isEqualTo("SASL_SSL");
                    assertThat(consumerProps.get(SaslConfigs.SASL_MECHANISM)).isEqualTo("SCRAM-SHA-256");
                    assertThat(context).hasSingleBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void failsFastWhenEnabledWithoutTopic() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "spring.kafka.bootstrap-servers=localhost:19092"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasMessageContaining("redpanda.topic");
                });
    }

    @Test
    void failsFastWhenConsumerHandlerPresentWithoutGroupId() {
        RedpandaMessageHandler handler = message -> {};
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1"
                )
                .withBean(RedpandaMessageHandler.class, () -> handler)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasMessageContaining("group-id");
                });
    }
}
