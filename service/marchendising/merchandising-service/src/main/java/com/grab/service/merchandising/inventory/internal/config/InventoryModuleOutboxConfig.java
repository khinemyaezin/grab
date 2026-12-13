package com.grab.service.merchandising.inventory.internal.config;

import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.OutboxActorHeaderSupplier;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.outbox.infrastructure.core.port.in.DeliverOutboxEventsUseCase;
import com.grab.outbox.infrastructure.inbox.ObservedProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.ProcessedEventRetention;
import com.grab.outbox.infrastructure.module.OutboxModule;
import com.grab.scheduling.infrastructure.ClusterSingletonTask;
import com.grab.scheduling.infrastructure.InboxScheduledJobs;
import com.grab.scheduling.infrastructure.ModuleJobScheduler;
import com.grab.scheduling.infrastructure.OutboxScheduledJobs;
import com.grab.scheduling.infrastructure.ScheduledJob;
import com.grab.scheduling.infrastructure.ShedLockSingletonJobExecutor;
import com.grab.workflow.infrastructure.participant.WorkflowStepReceiptRetention;
import com.inventory.adapter.persistence.outbox.InventoryOutboxEvent;
import io.micrometer.core.instrument.MeterRegistry;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.JpaContext;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
public class InventoryModuleOutboxConfig {

    @Bean("inventorySingletonJobExecutor")
    public SingletonJobExecutor inventorySingletonJobExecutor(
            @Qualifier("catalogDataSource") DataSource dataSource,
            @Value("${inventory.flyway.default-schema:inventory}") String schema,
            Environment environment,
            ObjectProvider<MeterRegistry> meters
    ) {
        MeterRegistry meterRegistry = meters.getIfAvailable();
        return ShedLockSingletonJobExecutor.fromProperties(
                dataSource, schema, environment, "inventory.scheduling", meterRegistry);
    }

    @Bean("inventoryOutboxModule")
    public OutboxModule<InventoryOutboxEvent> inventoryOutboxModule(
            JpaContext context,
            @Qualifier("inventoryTransactionManager") PlatformTransactionManager transactionManager,
            OutboxEventDispatcher dispatcher,
            Environment environment,
            ObjectProvider<MeterRegistry> meters,
            ObjectProvider<OutboxActorHeaderSupplier> actorHeaderSupplierProvider
    ) {
        EntityManager entityManager = context.getEntityManagerByManagedType(InventoryOutboxEvent.class);
        OutboxActorHeaderSupplier actorHeaderSupplier = actorHeaderSupplierProvider.getIfAvailable();
        return OutboxModule.builder("inventory", InventoryOutboxEvent.class, InventoryOutboxEvent::pending)
                .entityManager(entityManager)
                .transactionManager(transactionManager)
                .dispatcher(dispatcher)
                .properties(environment)
                .meterRegistry(meters.getIfAvailable())
                .actorHeaderSupplier(actorHeaderSupplier)
                .build();
    }

    @Bean("inventoryDomainEventProducer")
    public DomainEventProducer inventoryDomainEventProducer(
            @Qualifier("inventoryOutboxModule") OutboxModule<InventoryOutboxEvent> outbox
    ) {
        return outbox.producer();
    }

    @Bean("inventoryInProcessDomainEventPublisher")
    public DomainEventProducer inventoryInProcessDomainEventPublisher(
            ApplicationEventPublisher publisher
    ) {
        return (type, id, events) -> {
            if (events != null) {
                events.forEach(publisher::publishEvent);
            }
        };
    }

    @Bean("inventoryInboxDecorator")
    public UnaryOperator<ProcessedEventRepository> inventoryInboxDecorator(ObjectProvider<MeterRegistry> meters) {
        return repository -> ObservedProcessedEventRepository.withMetrics(repository, meters);
    }

    @Bean("inventoryProcessedEventRetention")
    public ProcessedEventRetention inventoryProcessedEventRetention(
            @Qualifier("inventoryProcessedEventRepository") ProcessedEventRepository processedEvents,
            @Qualifier("inventoryTransactionManager") PlatformTransactionManager transactionManager,
            @Value("${inventory.inbox.retention-ms:1209600000}") long retentionMs,
            @Value("${inventory.inbox.cleanup-batch-size:1000}") int batchSize
    ) {
        Duration retention = Duration.ofMillis(retentionMs);
        return new ProcessedEventRetention(
                "inventory", processedEvents, transactionManager, retention, batchSize);
    }

    @Bean("inventoryWorkflowStepReceiptRetention")
    public WorkflowStepReceiptRetention inventoryWorkflowStepReceiptRetention(
            @Qualifier("inventoryWorkflowStepReceiptCleaner") WorkflowStepReceiptCleaner receiptCleaner,
            @Qualifier("inventoryTransactionManager") PlatformTransactionManager transactionManager,
            @Value("${inventory.workflow.receipt.retention-ms:1209600000}") long retentionMs,
            @Value("${inventory.workflow.receipt.cleanup-batch-size:1000}") int batchSize
    ) {
        Duration retention = Duration.ofMillis(retentionMs);
        return new WorkflowStepReceiptRetention("inventory", receiptCleaner, transactionManager, retention, batchSize);
    }

    @Bean("inventoryJobScheduler")
    public ModuleJobScheduler inventoryJobScheduler(
            @Qualifier("inventoryOutboxModule") OutboxModule<InventoryOutboxEvent> outbox,
            @Qualifier("inventorySingletonJobExecutor") SingletonJobExecutor executor,
            @Qualifier("inventoryProcessedEventRetention") ProcessedEventRetention inbox,
            @Qualifier("inventoryWorkflowStepReceiptRetention") WorkflowStepReceiptRetention workflowReceipts,
            Environment environment
    ) {
        DeliverOutboxEventsUseCase<Long> delivery = outbox.delivery();
        List<ScheduledJob> outboxJobs = OutboxScheduledJobs.of("inventory", delivery::pollOnce, outbox.cleanupJob(),
                delivery::cleanupPublished, executor, environment);
        List<ScheduledJob> jobs = new ArrayList<>(outboxJobs);
        jobs.add(InboxScheduledJobs.of("inventory", inbox::purgeExpired, executor, environment));
        SingletonJob receiptJob = new SingletonJob(
                "inventory.workflow.receipt.cleanup",
                Duration.ofMinutes(30),
                Duration.ofMinutes(10)
        );
        ClusterSingletonTask receiptTask = new ClusterSingletonTask(
                receiptJob,
                executor,
                Duration.ofMinutes(10),
                Duration.ofHours(1),
                workflowReceipts::purgeExpired
        );
        jobs.add(receiptTask);
        return ModuleJobScheduler.fromProperties("inventory", jobs, environment);
    }
}
