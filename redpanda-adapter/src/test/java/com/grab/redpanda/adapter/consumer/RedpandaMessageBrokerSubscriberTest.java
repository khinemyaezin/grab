package com.grab.redpanda.adapter.consumer;

import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerSubscription;
import com.grab.framework.messaging.consumer.BrokerSubscriptionRequest;
import com.grab.framework.messaging.consumer.MessageBrokerSubscriber;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.config.RedpandaProperties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RedpandaMessageBrokerSubscriberTest {

    private static final String NOTIFICATION_TOPIC = "grab.notifications.v1";

    @Test
    void exposesSubscriberAndDeadLetterTemplateWhenProducerAndOutboxConsumerAreDisabled() {
        AutoConfigurations autoConfigurations = AutoConfigurations.of(RedpandaAdapterConfiguration.class);
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withConfiguration(autoConfigurations);

        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.producer.enabled=false",
                        "redpanda.consumer.enabled=false",
                        "spring.kafka.bootstrap-servers=localhost:19092"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNull();
                    assertThat(context).hasSingleBean(MessageBrokerSubscriber.class);
                    assertThat(context).hasBean("redpandaDeadLetterKafkaTemplate");
                    assertThat(context).doesNotHaveBean(MessageBrokerPublisher.class);
                });
    }

    @Test
    void broadcastSubscriptionsAssignDistinctInstanceGroupIdsLatestOffsetAndNonCommittingAck() {
        KafkaProperties kafkaProperties = new KafkaProperties();
        kafkaProperties.setBootstrapServers(List.of("localhost:19092"));
        RedpandaProperties redpandaProperties = new RedpandaProperties();
        Clock clock = Clock.systemUTC();

        RedpandaMessageBrokerSubscriber subscriber = new RedpandaMessageBrokerSubscriber(
                kafkaProperties,
                null,
                null,
                redpandaProperties,
                clock,
                false
        );

        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.broadcast(
                NOTIFICATION_TOPIC,
                "seller-bff.notifications",
                2
        );
        ConcurrentMessageListenerContainer<String, byte[]> containerOne = subscriber.buildContainer(request, message -> {});
        ConcurrentMessageListenerContainer<String, byte[]> containerTwo = subscriber.buildContainer(request, message -> {});

        ContainerProperties propsOne = containerOne.getContainerProperties();
        ContainerProperties propsTwo = containerTwo.getContainerProperties();
        String groupOne = propsOne.getGroupId();
        String groupTwo = propsTwo.getGroupId();

        assertThat(groupOne).startsWith("seller-bff.notifications.");
        assertThat(groupTwo).startsWith("seller-bff.notifications.");
        assertThat(groupOne).isNotEqualTo(groupTwo);
        assertThat(propsOne.getTopics()).containsExactly(NOTIFICATION_TOPIC);
        assertThat(propsOne.getAckMode()).isEqualTo(ContainerProperties.AckMode.MANUAL);
        assertThat(containerOne.getConcurrency()).isEqualTo(2);
        assertThat(containerOne.getBeanName()).isEqualTo("redpanda-subscriber-" + groupOne);

        ConsumerFactory<?, ?> factoryOne = subscriber.buildConsumerFactory(groupOne, request.deliveryMode());
        Map<String, Object> consumerConfigs = factoryOne.getConfigurationProperties();
        assertThat(consumerConfigs.get(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG)).isEqualTo("latest");
        assertThat(consumerConfigs.get(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG)).isEqualTo(false);
    }

    @Test
    void competingSubscriptionFailsFastWithoutDeadLetterOperations() {
        KafkaProperties kafkaProperties = new KafkaProperties();
        kafkaProperties.setBootstrapServers(List.of("localhost:19092"));
        RedpandaProperties redpandaProperties = new RedpandaProperties();
        Clock clock = Clock.systemUTC();

        RedpandaMessageBrokerSubscriber subscriber = new RedpandaMessageBrokerSubscriber(
                kafkaProperties,
                null,
                null,
                redpandaProperties,
                clock,
                false
        );

        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.competing(
                NOTIFICATION_TOPIC,
                "email-worker.notifications",
                1,
                Duration.ofDays(1),
                BrokerMessageFilter.acceptAll()
        );

        assertThatThrownBy(() -> subscriber.subscribe(request, message -> {}))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Dead-letter KafkaOperations is required");
    }

    @Test
    void competingSubscriptionUsesExactGroupIdEarliestOffsetDltAndDestroysCleanly() {
        KafkaProperties kafkaProperties = new KafkaProperties();
        kafkaProperties.setBootstrapServers(List.of("localhost:19092"));
        RedpandaProperties redpandaProperties = new RedpandaProperties();
        Clock clock = Clock.systemUTC();
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, byte[]> deadLetterTemplate = new KafkaTemplate<>((ProducerFactory<String, byte[]>) () -> null);

        RedpandaMessageBrokerSubscriber subscriber = new RedpandaMessageBrokerSubscriber(
                kafkaProperties,
                null,
                deadLetterTemplate,
                redpandaProperties,
                clock,
                false
        );

        BrokerSubscriptionRequest request = BrokerSubscriptionRequest.competing(
                NOTIFICATION_TOPIC,
                "email-worker.notifications",
                1,
                Duration.ofDays(1),
                "grab.notifications.custom.dlt",
                BrokerMessageFilter.acceptAll()
        );
        ConcurrentMessageListenerContainer<String, byte[]> container = subscriber.buildContainer(request, message -> {});
        ContainerProperties props = container.getContainerProperties();
        ConsumerFactory<?, ?> factory = subscriber.buildConsumerFactory(props.getGroupId(), request.deliveryMode());
        Map<String, Object> consumerConfigs = factory.getConfigurationProperties();

        assertThat(props.getGroupId()).isEqualTo("email-worker.notifications");
        assertThat(props.getAckMode()).isEqualTo(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        assertThat(consumerConfigs.get(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG)).isEqualTo("earliest");

        BrokerSubscription subscription = subscriber.subscribe(request, message -> {});
        assertThat(subscription.isActive()).isTrue();
        assertThat(subscriber.activeContainerCount()).isEqualTo(1);

        subscriber.destroy();
        assertThat(subscription.isActive()).isFalse();
        assertThat(subscriber.activeContainerCount()).isZero();

        assertThatThrownBy(() -> subscriber.subscribe(request, message -> {}))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("destroyed");
    }
}
