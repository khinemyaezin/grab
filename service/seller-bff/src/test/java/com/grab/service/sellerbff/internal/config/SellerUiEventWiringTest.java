package com.grab.service.sellerbff.internal.config;

import com.grab.framework.messaging.consumer.MessageBrokerSubscriber;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.sse.SellerSseProperties;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.sse.SellerUiEventSubscriber;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.sse.SseHub;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class SellerUiEventWiringTest {

    @Test
    void wiresRedpandaSubscriberAndLocalSseHubWhenRedpandaEnabled() {
        ConfigDataApplicationContextInitializer configInitializer = new ConfigDataApplicationContextInitializer();
        AutoConfigurations autoConfigurations = AutoConfigurations.of(RedpandaAdapterConfiguration.class);
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withInitializer(configInitializer)
                .withConfiguration(autoConfigurations)
                .withUserConfiguration(SellerSseConfig.class, SseHub.class, SellerUiEventSubscriber.class);

        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "seller.ui-events.auto-subscribe=false",
                        "spring.kafka.bootstrap-servers=localhost:19092"
                )
                .run(context -> {
                    Throwable startupFailure = context.getStartupFailure();
                    assertThat(startupFailure).isNull();
                    assertThat(context).hasSingleBean(MessageBrokerSubscriber.class);
                    assertThat(context).doesNotHaveBean(MessageBrokerPublisher.class);
                    assertThat(context).hasSingleBean(SellerSseProperties.class);
                    assertThat(context).hasSingleBean(SseHub.class);
                    assertThat(context).hasSingleBean(SellerUiEventSubscriber.class);
                });
    }
}
