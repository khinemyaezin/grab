package com.grab.service.workflow.internal.service;

import com.grab.framework.id.impl.CommonId;
import com.grab.service.workflow.internal.model.SignalMessage;
import com.grab.service.workflow.internal.model.SignalOutcome;
import com.grab.service.workflow.internal.model.SignalResult;
import com.grab.service.workflow.internal.port.inbound.WorkflowRuntimeSignalUseCase;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.runtime.port.RuntimeSignalResult;
import io.workflow.domain.runtime.port.WorkflowSignalIngress;
import io.workflow.domain.runtime.registry.WorkflowDefinitionCatalog;
import io.workflow.domain.runtime.security.ExactMatchScopeAuthorizer;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

@Service
public final class WorkflowRuntimeSignalService implements WorkflowRuntimeSignalUseCase {

    private final WorkflowSignalIngress signalIngress;
    private final WorkflowDefinitionCatalog definitionCatalog;
    private final WorkflowExecutionMetadataReader metadataReader;
    private final JacksonWorkflowPayloadCodec payloadCodec;
    private final Clock clock;

    public WorkflowRuntimeSignalService(
            WorkflowSignalIngress signalIngress,
            WorkflowDefinitionCatalog definitionCatalog,
            WorkflowExecutionMetadataReader metadataReader,
            JacksonWorkflowPayloadCodec payloadCodec,
            @Qualifier("workflowClock") Clock clock
    ) {
        this.signalIngress = Objects.requireNonNull(signalIngress, "signalIngress");
        this.definitionCatalog = Objects.requireNonNull(definitionCatalog, "definitionCatalog");
        this.metadataReader = Objects.requireNonNull(metadataReader, "metadataReader");
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public SignalResult accept(SignalMessage message) {
        String executionId = message.executionId().getValue();
        WorkflowExecutionMetadata metadata = metadataReader.findMetadata(executionId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow execution was not found: " + executionId));
        ExactMatchScopeAuthorizer.INSTANCE.authorize(metadata, message.callerScope());
        if (message.payloadVersion() != metadata.payloadVersion()) {
            throw new WorkflowCorrelationException("Signal payload version does not match the pinned execution version");
        }
        WorkflowDefinition<?, ?> definition = definitionCatalog.require(
                metadata.definitionName(),
                metadata.definitionVersion()
        );
        Object payload = readPayload(message, definition);
        Instant processingTime = clock.instant();
        WorkflowSignal signal = new WorkflowSignal(
                message.messageId(),
                executionId,
                message.nodeId(),
                message.logicalOperationId(),
                message.attemptId(),
                message.attempt(),
                message.phase(),
                WorkflowSignalOutcome.valueOf(message.outcome().name()),
                payload,
                message.failureClassification(),
                message.errorCode(),
                message.errorMessage(),
                message.payloadVersion(),
                message.occurredAt()
        );
        RuntimeSignalResult result = signalIngress.accept(message.callerScope(), signal, processingTime);
        return new SignalResult(new CommonId(result.executionId()), result.status().name(), result.duplicate());
    }

    private Object readPayload(SignalMessage message, WorkflowDefinition<?, ?> definition) {
        if (message.phase() == WorkflowPhase.COMPENSATION && message.outcome() == SignalOutcome.SUCCEEDED) {
            if (message.payloadJson() == null || message.payloadJson().isBlank()) {
                return WorkflowUnit.INSTANCE;
            }
            return payloadCodec.readTyped(message.payloadJson(), WorkflowUnit.class);
        }
        if (message.outcome() != SignalOutcome.SUCCEEDED) {
            if (message.payloadJson() == null || message.payloadJson().isBlank()) {
                return null;
            }
            return payloadCodec.readTyped(message.payloadJson(), Object.class);
        }
        if (!definition.nodes().containsKey(message.nodeId())) {
            throw new WorkflowCorrelationException("Signal node is not part of the pinned definition");
        }
        Class<?> payloadType = definition.nodes().get(message.nodeId()).outputType();
        if ((message.payloadJson() == null || message.payloadJson().isBlank()) && payloadType == WorkflowUnit.class) {
            return WorkflowUnit.INSTANCE;
        }
        if (message.payloadJson() == null || message.payloadJson().isBlank()) {
            return null;
        }
        return payloadCodec.readTyped(message.payloadJson(), payloadType);
    }
}
