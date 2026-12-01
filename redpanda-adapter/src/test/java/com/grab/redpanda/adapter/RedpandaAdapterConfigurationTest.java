package com.grab.redpanda.adapter;

import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.config.RedpandaProperties;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.redpanda.adapter.publisher.RedpandaPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;

import static org.assertj.core.api.Assertions.assertThat;

class RedpandaAdapterConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RedpandaAdapterConfiguration.class));

    @Test
    void remainsInactiveWhenDisabled() {
        contextRunner
                .withPropertyValues("redpanda.enabled=false")
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    assertThat(properties.isEnabled()).isFalse();
                    assertThat(context).doesNotHaveBean(RedpandaPublisher.class);
                    assertThat(context).doesNotHaveBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void activatesProducerWithoutConsumerWhenGroupIdOrHandlerIsAbsent() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.bootstrap-servers=localhost:19092",
                        "redpanda.topic=grab.events.v1"
                )
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    assertThat(properties.getTopic()).isEqualTo("grab.events.v1");
                    assertThat(context).hasSingleBean(RedpandaPublisher.class);
                    assertThat(context).doesNotHaveBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void activatesProducerAndConsumerWhenEnabledWithGroupIdAndHandler() {
        RedpandaMessageHandler handler = message -> {};
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.bootstrap-servers=localhost:19092",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.enabled=true",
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
                    assertThat(properties.getTopic()).isEqualTo("grab.events.v1");
                    assertThat(properties.resolvedDeadLetterTopic()).isEqualTo("grab.events.v1.grab.channel.events.v1.dlt");
                    assertThat(consumer.getGroupId()).isEqualTo("grab.channel.events.v1");
                    assertThat(consumer.getSubscribedEvents()).containsExactly(
                            "merchandising.catalog.product-published-to-channel",
                            "security.manifest.declared"
                    );
                    assertThat(consumer.getIgnoredEvents()).containsExactly("account.customer.registered");
                    assertThat(producer.getSendTimeout()).hasSeconds(5);
                    assertThat(context).hasSingleBean(RedpandaPublisher.class);
                    assertThat(container).isNotNull();
                });
    }

    @Test
    void bindsSecurityAndDeadLetterOverridePropertiesCleanly() {
        RedpandaMessageHandler handler = message -> {};
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.bootstrap-servers=redpanda:9092",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.security.protocol=SASL_SSL",
                        "redpanda.security.sasl-mechanism=SCRAM-SHA-256",
                        "redpanda.consumer.group-id=grab.account.events.v1",
                        "redpanda.consumer.dead-letter-topic=grab.events.custom.dlt",
                        "redpanda.consumer.auto-startup=false"
                )
                .withBean(RedpandaMessageHandler.class, () -> handler)
                .run(context -> {
                    RedpandaProperties properties = context.getBean(RedpandaProperties.class);
                    RedpandaProperties.SecurityProperties security = properties.getSecurity();
                    assertThat(properties.getBootstrapServers()).isEqualTo("redpanda:9092");
                    assertThat(properties.resolvedDeadLetterTopic()).isEqualTo("grab.events.custom.dlt");
                    assertThat(security.getProtocol()).isEqualTo("SASL_SSL");
                    assertThat(security.getSaslMechanism()).isEqualTo("SCRAM-SHA-256");
                    assertThat(context).hasSingleBean(ConcurrentMessageListenerContainer.class);
                });
    }
}
