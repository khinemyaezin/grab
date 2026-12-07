package com.grab.service.workflow.internal.config;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.UuidGenerator;
import com.grab.framework.mapper.IdMapper;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.RedpandaOutboxEventDispatcher;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
public class ServiceSharedConfiguration {

    @Bean
    public IdGenerator idGenerator() {
        return new UuidGenerator();
    }

    @Bean
    public IdMapper idMapper(IdGenerator idGenerator) {
        return new IdMapper(idGenerator);
    }

    @Bean
    @Primary
    @ConditionalOnProperty(prefix = "redpanda", name = "enabled", havingValue = "true")
    public OutboxEventDispatcher outboxEventDispatcher(
            ObjectProvider<RedpandaOutboxEventDispatcher> publisherProvider,
            RedpandaEventContractRegistry contractRegistry,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        OutboxEventDispatcher fallbackDispatcher = new InProcessOutboxEventDispatcher(applicationEventPublisher);
        RedpandaOutboxEventDispatcher publisher = publisherProvider.getIfAvailable();
        if (publisher == null) {
            return fallbackDispatcher;
        }
        return new ContractRoutingOutboxEventDispatcher(publisher, contractRegistry, fallbackDispatcher);
    }

    @Bean
    @ConditionalOnProperty(prefix = "redpanda", name = "enabled", havingValue = "false", matchIfMissing = true)
    public OutboxEventDispatcher inProcessOutboxEventDispatcher(ApplicationEventPublisher publisher) {
        return new InProcessOutboxEventDispatcher(publisher);
    }
}
