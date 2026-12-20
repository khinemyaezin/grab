package com.grab.workflow.infrastructure.config;

import com.grab.workflow.infrastructure.adapter.JpaWorkflowExecutionStore;
import com.grab.workflow.infrastructure.adapter.JpaWorkflowSignalReceiptStore;
import com.grab.workflow.infrastructure.adapter.JpaWorkflowStartReceiptStore;
import com.grab.workflow.infrastructure.entity.WorkflowSignalReceiptEntity;
import com.grab.workflow.infrastructure.entity.WorkflowStartReceiptEntity;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowSignalReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowStartReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import com.grab.workflow.infrastructure.service.JpaWorkflowTimerScheduler;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceiptStore;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceiptStore;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaContext;

@Configuration
public class WorkflowInfraConfig {

    @Bean
    public JacksonWorkflowPayloadCodec workflowPayloadCodec() {
        return new JacksonWorkflowPayloadCodec();
    }

    @Bean
    public JpaWorkflowExecutionStore workflowExecutionStore(
            WorkflowExecutionJpaRepository executionRepository,
            WorkflowNodeExecutionJpaRepository nodeExecutionRepository,
            WorkflowStartReceiptJpaRepository startReceiptRepository,
            JacksonWorkflowPayloadCodec payloadCodec
    ) {
        return new JpaWorkflowExecutionStore(
                executionRepository,
                nodeExecutionRepository,
                startReceiptRepository,
                payloadCodec
        );
    }

    @Bean
    public WorkflowStartReceiptStore workflowStartReceiptStore(
            WorkflowStartReceiptJpaRepository startReceiptRepository,
            JpaContext context
    ) {
        EntityManager entityManager = context.getEntityManagerByManagedType(WorkflowStartReceiptEntity.class);
        return new JpaWorkflowStartReceiptStore(startReceiptRepository, entityManager);
    }

    @Bean
    public WorkflowSignalReceiptStore workflowSignalReceiptStore(
            WorkflowSignalReceiptJpaRepository signalReceiptRepository,
            JpaContext context
    ) {
        EntityManager entityManager = context.getEntityManagerByManagedType(WorkflowSignalReceiptEntity.class);
        return new JpaWorkflowSignalReceiptStore(signalReceiptRepository, entityManager);
    }

    @Bean
    public JpaWorkflowTimerScheduler workflowTimerScheduler(WorkflowTimerJpaRepository timerRepository) {
        return new JpaWorkflowTimerScheduler(timerRepository);
    }
}
