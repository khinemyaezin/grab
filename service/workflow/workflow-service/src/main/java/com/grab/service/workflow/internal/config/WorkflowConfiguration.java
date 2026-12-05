package com.grab.service.workflow.internal.config;

import com.grab.framework.workflow.WorkflowDefinition;
import com.grab.framework.workflow.WorkflowDefinitionProvider;
import com.grab.framework.workflow.WorkflowDefinitionRegistry;
import com.grab.framework.workflow.WorkflowDispatchPublisher;
import com.grab.framework.workflow.WorkflowExecutionStore;
import com.grab.framework.workflow.WorkflowFingerprint;
import com.grab.framework.workflow.WorkflowHistoryStore;
import com.grab.framework.workflow.WorkflowIdentity;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowRuntime;
import com.grab.framework.workflow.WorkflowSignalReceiptStore;
import com.grab.framework.workflow.WorkflowStartReceiptStore;
import com.grab.framework.workflow.WorkflowTimerScheduler;
import com.grab.framework.workflow.WorkflowTransitionEngine;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class WorkflowConfiguration {

    @Bean(name = "workflowDefinitionRegistry")
    public WorkflowDefinitionRegistry workflowDefinitionRegistry(
            ObjectProvider<WorkflowDefinitionProvider<?, ?>> providers,
            WorkflowPayloadCodec payloadCodec
    ) {
        WorkflowDefinitionRegistry registry = new WorkflowDefinitionRegistry();
        List<WorkflowDefinitionProvider<?, ?>> discovered = providers.orderedStream().toList();
        for (WorkflowDefinitionProvider<?, ?> provider : discovered) {
            WorkflowDefinition<?, ?> definition = provider.definition();
            WorkflowIdentity identity = provider.identity();
            int payloadVersion = identity.payloadVersion();
            payloadCodec.require(definition, payloadVersion);
            registry.register(provider);
        }
        return registry;
    }

    @Bean
    public Clock workflowClock() {
        return Clock.systemUTC();
    }

    @Bean
    public WorkflowRuntime workflowRuntime(
            WorkflowDefinitionRegistry definitions,
            WorkflowExecutionStore executionStore,
            WorkflowStartReceiptStore startReceiptStore,
            WorkflowSignalReceiptStore signalReceiptStore,
            WorkflowHistoryStore historyStore,
            WorkflowDispatchPublisher dispatchPublisher,
            WorkflowTimerScheduler timerScheduler,
            WorkflowFingerprint fingerprint
    ) {
        return new WorkflowRuntime(
                definitions,
                new WorkflowTransitionEngine(fingerprint),
                executionStore,
                startReceiptStore,
                signalReceiptStore,
                historyStore,
                dispatchPublisher,
                timerScheduler,
                fingerprint
        );
    }
}
