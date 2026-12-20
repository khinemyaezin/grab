package io.workflow.domain.runtime.service;

import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.core.exception.WorkflowIdempotencyConflictException;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.api.WorkflowTransitionEngine;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.state.WorkflowTransition;
import io.workflow.domain.runtime.port.RuntimeOperationResult;
import io.workflow.domain.runtime.port.RuntimeSignalResult;
import io.workflow.domain.runtime.port.RuntimeStartResult;
import io.workflow.domain.runtime.port.StartWorkflowCommand;
import io.workflow.domain.runtime.port.WorkflowExecutionStarter;
import io.workflow.domain.runtime.port.WorkflowSignalIngress;
import io.workflow.domain.runtime.port.WorkflowTimerProcessor;
import io.workflow.domain.runtime.registry.WorkflowDefinitionCatalog;
import io.workflow.domain.runtime.registry.WorkflowStartValidator;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceipt;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceiptStatus;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceiptStore;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceipt;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceiptStore;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;

import java.time.Instant;
import java.util.Objects;

public final class DefaultWorkflowRuntime implements
        WorkflowExecutionStarter,
        WorkflowSignalIngress,
        WorkflowTimerProcessor {

    private final WorkflowDefinitionCatalog definitionCatalog;
    private final WorkflowStartValidator startValidator;
    private final WorkflowTransitionEngine engine;
    private final WorkflowExecutionRepository executionRepository;
    private final WorkflowStartReceiptStore startReceiptStore;
    private final WorkflowSignalReceiptStore signalReceiptStore;
    private final WorkflowExecutionLoader loader;
    private final WorkflowTransitionRecorder recorder;

    public DefaultWorkflowRuntime(
            WorkflowDefinitionCatalog definitionCatalog,
            WorkflowStartValidator startValidator,
            WorkflowTransitionEngine engine,
            WorkflowExecutionRepository executionRepository,
            WorkflowStartReceiptStore startReceiptStore,
            WorkflowSignalReceiptStore signalReceiptStore,
            WorkflowExecutionLoader loader,
            WorkflowTransitionRecorder recorder
    ) {
        this.definitionCatalog = Objects.requireNonNull(definitionCatalog, "definitionCatalog");
        this.startValidator = Objects.requireNonNull(startValidator, "startValidator");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.executionRepository = Objects.requireNonNull(executionRepository, "executionRepository");
        this.startReceiptStore = Objects.requireNonNull(startReceiptStore, "startReceiptStore");
        this.signalReceiptStore = Objects.requireNonNull(signalReceiptStore, "signalReceiptStore");
        this.loader = Objects.requireNonNull(loader, "loader");
        this.recorder = Objects.requireNonNull(recorder, "recorder");
    }

    @Override
    public RuntimeStartResult start(StartWorkflowCommand command, Instant now) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(now, "now");
        WorkflowDefinition<?, ?> definition = definitionCatalog.require(
                command.definitionName(),
                command.definitionVersion()
        );
        startValidator.validateStart(definition, command.callerScope(), command.input());
        WorkflowStartReceipt existingReceipt = startReceiptStore
                .find(command.callerScope(), command.idempotencyKey())
                .orElse(null);
        if (existingReceipt != null) {
            boolean conflict = !existingReceipt.definitionName().equals(command.definitionName())
                    || existingReceipt.definitionVersion() != command.definitionVersion();
            if (conflict) {
                throw new WorkflowIdempotencyConflictException(
                        "Idempotency key was reused for a different workflow definition"
                );
            }
            WorkflowStoredExecution existing = executionRepository.find(existingReceipt.executionId(), definition)
                    .orElseThrow(() -> new IllegalStateException("Start receipt references a missing execution"));
            return new RuntimeStartResult(existing, true);
        }
        WorkflowTransition transition = startTyped(definition, command, now);
        WorkflowStoredExecution initial = new WorkflowStoredExecution(
                command.callerScope(),
                command.payloadVersion(),
                command.idempotencyKey(),
                transition.state(),
                now,
                now,
                0L
        );
        WorkflowStoredExecution saved = recorder.createAndRecord(initial, transition);
        startReceiptStore.insert(new WorkflowStartReceipt(
                command.callerScope(),
                command.idempotencyKey(),
                command.definitionName(),
                command.definitionVersion(),
                command.executionId(),
                now
        ));
        return new RuntimeStartResult(saved, false);
    }

    @Override
    public RuntimeSignalResult accept(String callerScope, WorkflowSignal signal, Instant now) {
        Objects.requireNonNull(signal, "signal");
        Objects.requireNonNull(now, "now");
        WorkflowExecutionMetadata metadata = loader.requireAuthorizedMetadata(signal.executionId(), callerScope);
        if (signal.payloadVersion() != metadata.payloadVersion()) {
            throw new WorkflowCorrelationException("Signal payload version does not match execution");
        }
        WorkflowSignalReceipt existingMessage = signalReceiptStore.findByMessageId(signal.messageId()).orElse(null);
        if (existingMessage != null) {
            return new RuntimeSignalResult(metadata.executionId(), metadata.status(), true, SignalDisposition.DUPLICATE);
        }
        WorkflowExecutionLoader.LoadedExecution loaded = loader.load(metadata);
        WorkflowTransition transition = engine.accept(loaded.definition(), loaded.stored().state(), signal, now);
        insertSignalReceipt(signal, now);
        WorkflowStoredExecution saved = recorder.persistIfChanged(loaded.stored(), transition, now);
        boolean duplicate = transition.signalDisposition() == SignalDisposition.DUPLICATE;
        return new RuntimeSignalResult(
                saved.state().executionId(),
                saved.state().status(),
                duplicate,
                transition.signalDisposition()
        );
    }

    @Override
    public RuntimeOperationResult onTimer(WorkflowTimerClaim claim, Instant now) {
        Objects.requireNonNull(claim, "claim");
        Objects.requireNonNull(now, "now");
        WorkflowExecutionMetadata metadata = loader.requireMetadata(claim.executionId());
        WorkflowExecutionLoader.LoadedExecution loaded = loader.load(metadata);
        WorkflowTransition transition = engine.onTimer(loaded.definition(), loaded.stored().state(), claim.timer(), now);
        WorkflowStoredExecution saved = recorder.persistIfChanged(loaded.stored(), transition, now);
        return new RuntimeOperationResult(saved.state().executionId(), saved.state().status());
    }

    private <I, O> WorkflowTransition startTyped(
            WorkflowDefinition<I, O> definition,
            StartWorkflowCommand command,
            Instant now
    ) {
        I typedInput = definition.inputType().cast(command.input());
        return engine.start(
                definition,
                command.executionId(),
                command.callerScope(),
                command.payloadVersion(),
                typedInput,
                now
        );
    }

    private void insertSignalReceipt(WorkflowSignal signal, Instant now) {
        WorkflowSignalReceipt receipt = new WorkflowSignalReceipt(
                signal.messageId(),
                signal.executionId(),
                signal.nodeId(),
                signal.logicalOperationId(),
                signal.attemptId(),
                signal.attempt(),
                signal.phase(),
                signal.payloadVersion(),
                signal.outcome(),
                WorkflowSignalReceiptStatus.PROCESSED,
                now,
                now
        );
        signalReceiptStore.insert(receipt);
    }
}
