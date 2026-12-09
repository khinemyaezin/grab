package com.grab.service.workflow.internal.config;

import com.grab.service.workflow.internal.adapter.outbound.notification.NotifyingWorkflowExecutionRepository;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalNotificationMapper;
import com.grab.service.workflow.internal.config.tracing.MdcCopyingTaskDecorator;
import io.workflow.domain.engine.api.WorkflowTransitionEngine;
import io.workflow.domain.engine.api.WorkflowTransitionEngineFactory;
import io.workflow.domain.runtime.registry.InMemoryWorkflowDefinitionRegistry;
import io.workflow.domain.runtime.registry.WorkflowDefinitionCatalog;
import io.workflow.domain.runtime.registry.WorkflowDefinitionProvider;
import io.workflow.domain.runtime.registry.WorkflowStartValidator;
import io.workflow.domain.runtime.security.ExactMatchScopeAuthorizer;
import io.workflow.domain.runtime.service.DefaultWorkflowRuntime;
import io.workflow.domain.runtime.service.WorkflowExecutionLoader;
import io.workflow.domain.runtime.service.WorkflowTransitionRecorder;
import io.workflow.domain.runtime.spi.dispatch.WorkflowDispatchPublisher;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceiptStore;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceiptStore;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerScheduler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.Executor;

@Configuration(proxyBeanMethods = false)
public class WorkflowConfiguration {

    @Bean(name = "workflowDefinitionRegistry")
    public InMemoryWorkflowDefinitionRegistry workflowDefinitionRegistry(
            ObjectProvider<WorkflowDefinitionProvider<?, ?>> providers
    ) {
        InMemoryWorkflowDefinitionRegistry registry = new InMemoryWorkflowDefinitionRegistry();
        List<WorkflowDefinitionProvider<?, ?>> discovered = providers.orderedStream().toList();
        for (WorkflowDefinitionProvider<?, ?> provider : discovered) {
            registry.register(provider);
        }
        return registry;
    }

    @Bean
    public Clock workflowClock() {
        return Clock.systemUTC();
    }

    @Bean("workflowUiEventExecutor")
    public Executor workflowUiEventExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(256);
        executor.setThreadNamePrefix("workflow-ui-event-");
        MdcCopyingTaskDecorator taskDecorator = new MdcCopyingTaskDecorator();
        executor.setTaskDecorator(taskDecorator);
        executor.initialize();
        return executor;
    }

    @Bean
    public DefaultWorkflowRuntime workflowRuntime(
            WorkflowDefinitionCatalog definitionCatalog,
            WorkflowStartValidator startValidator,
            WorkflowExecutionRepository executionRepository,
            WorkflowExecutionMetadataReader metadataReader,
            WorkflowStartReceiptStore startReceiptStore,
            WorkflowSignalReceiptStore signalReceiptStore,
            WorkflowDispatchPublisher dispatchPublisher,
            WorkflowTimerScheduler timerScheduler,
            ApplicationEventPublisher eventPublisher,
            ObjectProvider<WorkflowTerminalNotificationMapper<?>> notificationMappers
    ) {
        List<WorkflowTerminalNotificationMapper<?>> mappers = notificationMappers.orderedStream().toList();
        WorkflowExecutionRepository notifyingRepository = new NotifyingWorkflowExecutionRepository(
                executionRepository,
                eventPublisher,
                mappers
        );
        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransitionRecorder recorder = new WorkflowTransitionRecorder(
                notifyingRepository,
                dispatchPublisher,
                timerScheduler
        );
        WorkflowExecutionLoader loader = new WorkflowExecutionLoader(
                definitionCatalog,
                notifyingRepository,
                metadataReader,
                ExactMatchScopeAuthorizer.INSTANCE
        );
        return new DefaultWorkflowRuntime(
                definitionCatalog,
                startValidator,
                engine,
                notifyingRepository,
                startReceiptStore,
                signalReceiptStore,
                loader,
                recorder
        );
    }
}
