package com.grab.service.workflow.internal.config;

import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.outbox.infrastructure.core.port.in.DeliverOutboxEventsUseCase;
import com.grab.outbox.infrastructure.module.OutboxModule;
import com.grab.scheduling.infrastructure.ClusterSingletonTask;
import com.grab.scheduling.infrastructure.ModuleJobScheduler;
import com.grab.scheduling.infrastructure.OutboxScheduledJobs;
import com.grab.scheduling.infrastructure.ScheduledJob;
import com.grab.scheduling.infrastructure.ShedLockSingletonJobExecutor;
import com.grab.workflow.infrastructure.outbox.WorkflowOutboxEvent;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowSignalReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowStartReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import com.grab.workflow.infrastructure.service.OutboxWorkflowDispatchPublisher;
import com.grab.workflow.infrastructure.service.WorkflowRetentionCleaner;
import io.micrometer.core.instrument.MeterRegistry;
import io.workflow.domain.runtime.spi.dispatch.WorkflowDispatchPublisher;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.JpaContext;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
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

    @Bean("workflowRetentionCleaner")
    public WorkflowRetentionCleaner workflowRetentionCleaner(
            WorkflowExecutionJpaRepository executionRepository,
            WorkflowNodeExecutionJpaRepository nodeRepository,
            WorkflowTimerJpaRepository timerRepository,
            WorkflowSignalReceiptJpaRepository signalReceiptRepository,
            WorkflowStartReceiptJpaRepository startReceiptRepository,
            @Qualifier("workflowsTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("workflowClock") Clock clock,
            @Value("${workflows.retention.ttl-ms:2592000000}") long ttlMs,
            @Value("${workflows.retention.batch-size:200}") int batchSize
    ) {
        Duration retention = Duration.ofMillis(ttlMs);
        return new WorkflowRetentionCleaner(
                executionRepository,
                nodeRepository,
                timerRepository,
                signalReceiptRepository,
                startReceiptRepository,
                transactionManager,
                retention,
                batchSize,
                clock
        );
    }

    @Bean("workflowsJobScheduler")
    public ModuleJobScheduler workflowsJobScheduler(
            @Qualifier("workflowsOutboxModule") OutboxModule<WorkflowOutboxEvent> outbox,
            @Qualifier("workflowsSingletonJobExecutor") SingletonJobExecutor executor,
            @Qualifier("workflowRetentionCleaner") WorkflowRetentionCleaner retentionCleaner,
            Environment environment,
            @Value("${workflows.retention.initial-delay-ms:600000}") long initialDelayMs,
            @Value("${workflows.retention.fixed-delay-ms:3600000}") long fixedDelayMs
    ) {
        DeliverOutboxEventsUseCase<Long> delivery = outbox.delivery();
        List<ScheduledJob> outboxJobs = OutboxScheduledJobs.of(
                "workflows",
                delivery::pollOnce,
                outbox.cleanupJob(),
                delivery::cleanupPublished,
                executor,
                environment
        );
        List<ScheduledJob> jobs = new ArrayList<>(outboxJobs);
        SingletonJob retentionJob = new SingletonJob(
                "workflows.execution.retention",
                Duration.ofMinutes(30),
                Duration.ofMinutes(10)
        );
        ClusterSingletonTask retentionTask = new ClusterSingletonTask(
                retentionJob,
                executor,
                Duration.ofMillis(initialDelayMs),
                Duration.ofMillis(fixedDelayMs),
                retentionCleaner::purgeExpired
        );
        jobs.add(retentionTask);
        return ModuleJobScheduler.fromProperties("workflows", jobs, environment);
    }

    @Bean
    public WorkflowDispatchPublisher workflowDispatchPublisher(
            @Qualifier("workflowDomainEventProducer") DomainEventProducer domainEventProducer,
            JacksonWorkflowPayloadCodec payloadCodec
    ) {
        return new OutboxWorkflowDispatchPublisher(domainEventProducer, payloadCodec);
    }
}
