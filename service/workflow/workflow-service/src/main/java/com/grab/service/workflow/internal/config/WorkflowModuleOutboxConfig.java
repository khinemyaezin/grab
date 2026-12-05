package com.grab.service.workflow.internal.config;

import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.framework.workflow.WorkflowDispatchPublisher;
import com.grab.outbox.infrastructure.core.port.in.DeliverOutboxEventsUseCase;
import com.grab.outbox.infrastructure.module.OutboxModule;
import com.grab.scheduling.infrastructure.ModuleJobScheduler;
import com.grab.scheduling.infrastructure.OutboxScheduledJobs;
import com.grab.scheduling.infrastructure.ScheduledJob;
import com.grab.scheduling.infrastructure.ShedLockSingletonJobExecutor;
import com.grab.workflow.infrastructure.outbox.WorkflowOutboxEvent;
import com.grab.workflow.infrastructure.service.OutboxWorkflowDispatchPublisher;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.JpaContext;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;
import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
public class WorkflowModuleOutboxConfig {

    @Bean("workflowsSingletonJobExecutor")
    public SingletonJobExecutor workflowsSingletonJobExecutor(
            @Qualifier("workflowsDataSource") DataSource dataSource,
            @Value("${workflows.flyway.default-schema:workflows}") String schema,
            Environment environment,
            ObjectProvider<MeterRegistry> meters
    ) {
        MeterRegistry meterRegistry = meters.getIfAvailable();
        return ShedLockSingletonJobExecutor.fromProperties(
                dataSource,
                schema,
                environment,
                "workflows.scheduling",
                meterRegistry
        );
    }

    @Bean("workflowsOutboxModule")
    public OutboxModule<WorkflowOutboxEvent> workflowsOutboxModule(
            JpaContext context,
            @Qualifier("workflowsTransactionManager") PlatformTransactionManager transactionManager,
            OutboxEventDispatcher dispatcher,
            Environment environment,
            ObjectProvider<MeterRegistry> meters
    ) {
        EntityManager entityManager = context.getEntityManagerByManagedType(WorkflowOutboxEvent.class);
        MeterRegistry meterRegistry = meters.getIfAvailable();
        return OutboxModule.builder("workflows", WorkflowOutboxEvent.class, WorkflowOutboxEvent::pending)
                .entityManager(entityManager)
                .transactionManager(transactionManager)
                .dispatcher(dispatcher)
                .properties(environment)
                .meterRegistry(meterRegistry)
                .build();
    }

    @Bean("workflowDomainEventProducer")
    public DomainEventProducer workflowDomainEventProducer(
            @Qualifier("workflowsOutboxModule") OutboxModule<WorkflowOutboxEvent> outbox
    ) {
        return outbox.producer();
    }

    @Bean("workflowsJobScheduler")
    public ModuleJobScheduler workflowsJobScheduler(
            @Qualifier("workflowsOutboxModule") OutboxModule<WorkflowOutboxEvent> outbox,
            @Qualifier("workflowsSingletonJobExecutor") SingletonJobExecutor executor,
            Environment environment
    ) {
        DeliverOutboxEventsUseCase<Long> delivery = outbox.delivery();
        List<ScheduledJob> jobs = OutboxScheduledJobs.of(
                "workflows",
                delivery::pollOnce,
                outbox.cleanupJob(),
                delivery::cleanupPublished,
                executor,
                environment
        );
        return ModuleJobScheduler.fromProperties("workflows", jobs, environment);
    }

    @Bean
    public WorkflowDispatchPublisher workflowDispatchPublisher(
            @Qualifier("workflowDomainEventProducer") DomainEventProducer domainEventProducer
    ) {
        return new OutboxWorkflowDispatchPublisher(domainEventProducer);
    }
}
