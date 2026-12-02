package com.grab.outbox.redpanda.adapter;

import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.redpanda.adapter.publisher.RedpandaPublisher;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@AutoConfiguration(before = RedpandaAdapterConfiguration.class)
@ConditionalOnClass({RedpandaPublisher.class, RedpandaMessageHandler.class})
@ConditionalOnProperty(prefix = "redpanda", name = "enabled", havingValue = "true")
public class OutboxRedpandaAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(RedpandaEventContractRegistry.class)
    RedpandaEventContractRegistry redpandaEventContractRegistry(
            ObjectProvider<RedpandaEventContractContributor> contributorsProvider,
            ObjectProvider<RedpandaEventContract<?>> contractsProvider
    ) {
        List<RedpandaEventContract<?>> allContracts = new ArrayList<>();
        for (RedpandaEventContractContributor contributor : contributorsProvider) {
            Collection<RedpandaEventContract<?>> contributed = contributor.contracts();
            if (contributed != null) {
                allContracts.addAll(contributed);
            }
        }
        for (RedpandaEventContract<?> contract : contractsProvider) {
            allContracts.add(contract);
        }
        return new DefaultRedpandaEventContractRegistry(allContracts);
    }

    @Bean
    @ConditionalOnProperty(prefix = "redpanda.producer", name = "enabled", havingValue = "true", matchIfMissing = true)
    @ConditionalOnMissingBean(OutboxEventDispatcher.class)
    OutboxEventDispatcher redpandaOutboxEventDispatcher(
            RedpandaPublisher redpandaPublisher,
            RedpandaEventContractRegistry contractRegistry
    ) {
        return new RedpandaOutboxEventDispatcher(redpandaPublisher, contractRegistry);
    }

    @Bean
    @ConditionalOnProperty(prefix = "redpanda.consumer", name = "enabled", havingValue = "true", matchIfMissing = true)
    @Conditional(ConsumerGroupConfiguredCondition.class)
    @ConditionalOnMissingBean(RedpandaMessageHandler.class)
    RedpandaMessageHandler outboxContextRedpandaMessageHandler(
            RedpandaEventContractRegistry contractRegistry,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        return new OutboxContextRedpandaMessageHandler(contractRegistry, applicationEventPublisher);
    }

    static final class ConsumerGroupConfiguredCondition extends SpringBootCondition {

        @Override
        public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
            Environment environment = context.getEnvironment();
            String redpandaGroupId = environment.getProperty("redpanda.consumer.group-id", "");
            if (!redpandaGroupId.isBlank()) {
                return ConditionOutcome.match("Configured redpanda.consumer.group-id");
            }
            String springGroupId = environment.getProperty("spring.kafka.consumer.group-id", "");
            if (!springGroupId.isBlank()) {
                return ConditionOutcome.match("Configured spring.kafka.consumer.group-id");
            }
            return ConditionOutcome.noMatch(
                    "Neither redpanda.consumer.group-id nor spring.kafka.consumer.group-id is configured"
            );
        }
    }
}
