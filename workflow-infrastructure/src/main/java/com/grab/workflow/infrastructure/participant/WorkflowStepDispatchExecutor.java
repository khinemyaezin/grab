package com.grab.workflow.infrastructure.participant;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import com.grab.workflow.infrastructure.serialization.WorkflowPayloadCodecException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.model.DescriptorCompensation;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.contract.WorkflowTaskDispatchMessage;
import io.workflow.domain.participant.contract.WorkflowTaskOutcomeMessage;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class WorkflowStepDispatchExecutor {

    private static final Logger log = Loggers.getLogger(WorkflowStepDispatchExecutor.class);

    private final String moduleName;
    private final Map<String, WorkflowStepHandler<?, ?>> forwardHandlers;
    private final Map<String, CompensableStepHandler<?, ?, ?>> compensationHandlers;
    private final TransactionTemplate transaction;
    private final WorkflowStepReceiptRepository receiptRepository;
    private final DomainEventProducer domainEventProducer;
    private final JacksonWorkflowPayloadCodec payloadCodec;
    private final Clock clock;

    public WorkflowStepDispatchExecutor(
            String moduleName,
            List<WorkflowStepHandler<?, ?>> handlers,
            PlatformTransactionManager transactionManager,
            WorkflowStepReceiptRepository receiptRepository,
            DomainEventProducer domainEventProducer,
            JacksonWorkflowPayloadCodec payloadCodec,
            Clock clock
    ) {
        this.moduleName = requireText(moduleName, "moduleName");
        Objects.requireNonNull(handlers, "handlers");
        Objects.requireNonNull(transactionManager, "transactionManager");
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.receiptRepository = Objects.requireNonNull(receiptRepository, "receiptRepository");
        this.domainEventProducer = Objects.requireNonNull(domainEventProducer, "domainEventProducer");
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
        this.clock = Objects.requireNonNull(clock, "clock");

        Map<String, WorkflowStepHandler<?, ?>> forward = new LinkedHashMap<>();
        Map<String, CompensableStepHandler<?, ?, ?>> compensation = new LinkedHashMap<>();
        for (WorkflowStepHandler<?, ?> handler : handlers) {
            Objects.requireNonNull(handler, "handler");
            WorkflowStepDescriptor<?, ?, ?> descriptor = Objects.requireNonNull(handler.descriptor(), "descriptor");
            String forwardOp = descriptor.operation().name();
            WorkflowStepHandler<?, ?> previousForward = forward.put(forwardOp, handler);
            if (previousForward != null) {
                throw new IllegalArgumentException("Duplicate forward workflow step handler for " + forwardOp);
            }
            DescriptorCompensation<?, ?, ?> descriptorComp = descriptor.compensation();
            boolean isCompensableDescriptor = descriptorComp instanceof DescriptorCompensation.Compensable<?, ?, ?>;
            boolean isCompensableHandler = handler instanceof CompensableStepHandler<?, ?, ?>;
            if (isCompensableDescriptor && !isCompensableHandler) {
                throw new IllegalArgumentException(
                        "Compensable workflow step descriptor requires CompensableStepHandler for " + forwardOp
                );
            }
            if (!isCompensableDescriptor && isCompensableHandler) {
                throw new IllegalArgumentException(
                        "CompensableStepHandler requires compensable workflow step descriptor for " + forwardOp
                );
            }
            if (isCompensableHandler) {
                CompensableStepHandler<?, ?, ?> compensable = (CompensableStepHandler<?, ?, ?>) handler;
                DescriptorCompensation.Compensable<?, ?, ?> comp =
                        (DescriptorCompensation.Compensable<?, ?, ?>) descriptorComp;
                String compOp = comp.operation();
                CompensableStepHandler<?, ?, ?> previousComp = compensation.put(compOp, compensable);
                if (previousComp != null) {
                    throw new IllegalArgumentException("Duplicate compensation workflow step handler for " + compOp);
                }
            }
        }
        this.forwardHandlers = Collections.unmodifiableMap(forward);
        this.compensationHandlers = Collections.unmodifiableMap(compensation);
    }

    public String moduleName() {
        return moduleName;
    }

    public Set<String> forwardOperations() {
        return forwardHandlers.keySet();
    }

    public Set<String> compensationOperations() {
        return compensationHandlers.keySet();
    }

    public boolean owns(String operation, WorkflowPhase phase) {
        return resolveHandler(operation, phase) != null;
    }

    public boolean handle(WorkflowTaskDispatchEvent event) {
        Objects.requireNonNull(event, "event");
        WorkflowTaskDispatchMessage message = event.toMessage();
        String operation = message.operation();
        WorkflowPhase phase = message.phase();
        WorkflowStepHandler<?, ?> handler = resolveHandler(operation, phase);
        if (handler == null) {
            return false;
        }
        StepCall call = toStepCall(message);
        try {
            transaction.executeWithoutResult(status -> executeAtomically(message, handler, call));
        } catch (ConcurrentReceiptRaceException race) {
            transaction.executeWithoutResult(status -> replayAfterConcurrentRace(message));
        } catch (DomainException domainException) {
            handleDomainException(message, domainException);
        } catch (WorkflowPayloadCodecException codecException) {
            String errorMessage = codecException.getMessage();
            recordAndEmitNonRetryableFailure(message, "workflow.participant.invalid_payload", errorMessage);
        } catch (StepContractException contractException) {
            String errorMessage = contractException.getMessage();
            recordAndEmitNonRetryableFailure(message, "workflow.participant.contract_violation", errorMessage);
        } catch (IllegalArgumentException | SecurityException validationException) {
            String errorCode = validationException instanceof SecurityException
                    ? "workflow.participant.access_denied"
                    : "workflow.participant.invalid_request";
            String errorMessage = validationException.getMessage();
            recordAndEmitNonRetryableFailure(message, errorCode, errorMessage);
        } catch (RuntimeException transientException) {
            logTransientFailure(message, transientException);
            String errorMessage = transientException.getMessage();
            emitRetryableFailure(message, "workflow.participant.transient_error", errorMessage);
        }
        return true;
    }

    private void handleDomainException(WorkflowTaskDispatchMessage message, DomainException domainException) {
        MessageSource source = domainException.getMessageSource();
        String errorCode = source != null ? source.code() : "workflow.participant.domain_error";
        ErrorCategory category = source != null ? source.kind() : ErrorCategory.INTERNAL;
        String errorMessage = domainException.getMessage();
        if (category == ErrorCategory.INTERNAL) {
            logTransientFailure(message, domainException);
            emitRetryableFailure(message, errorCode, errorMessage);
            return;
        }
        recordAndEmitNonRetryableFailure(message, errorCode, errorMessage);
    }

    private void logTransientFailure(WorkflowTaskDispatchMessage message, RuntimeException transientException) {
        log.warn(
                "Transient failure executing workflow step module={} op={} logicalOpId={}",
                moduleName,
                message.operation(),
                message.logicalOperationId(),
                transientException
        );
    }

    private void executeAtomically(
            WorkflowTaskDispatchMessage message,
            WorkflowStepHandler<?, ?> handler,
            StepCall call
    ) {
        String logicalOperationId = message.logicalOperationId();
        Optional<WorkflowStepReceipt> existing = receiptRepository.findByLogicalOperationId(logicalOperationId);
        if (existing.isPresent()) {
            WorkflowStepReceipt receipt = existing.orElseThrow();
            replayExistingReceipt(message, receipt);
            return;
        }
        String resultJson = invokeHandler(handler, message, call);
        Instant now = clock.instant();
        WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                logicalOperationId,
                message.operation(),
                message.phase(),
                WorkflowSignalOutcome.SUCCEEDED,
                resultJson,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                now
        );
        boolean inserted = receiptRepository.saveIfAbsent(receipt);
        if (!inserted) {
            throw new ConcurrentReceiptRaceException();
        }
        WorkflowTaskOutcomeEvent outcome = outcomeFromReceipt(message, receipt, now);
        String executionId = message.executionId();
        publishOutcome(executionId, outcome);
    }

    private void replayAfterConcurrentRace(WorkflowTaskDispatchMessage message) {
        String logicalOperationId = message.logicalOperationId();
        Optional<WorkflowStepReceipt> found = receiptRepository.findByLogicalOperationId(logicalOperationId);
        WorkflowStepReceipt winner = found.orElseThrow(() -> new IllegalStateException(
                "Concurrent workflow step receipt disappeared for " + logicalOperationId
        ));
        replayExistingReceipt(message, winner);
    }

    private void replayExistingReceipt(WorkflowTaskDispatchMessage message, WorkflowStepReceipt receipt) {
        Instant now = clock.instant();
        WorkflowTaskOutcomeEvent replayed = outcomeFromReceipt(message, receipt, now);
        String executionId = message.executionId();
        publishOutcome(executionId, replayed);
    }

    private void recordAndEmitNonRetryableFailure(
            WorkflowTaskDispatchMessage message,
            String errorCode,
            String errorMessage
    ) {
        try {
            transaction.executeWithoutResult(status ->
                    persistNonRetryableFailure(message, errorCode, errorMessage)
            );
        } catch (ConcurrentReceiptRaceException race) {
            transaction.executeWithoutResult(status -> replayAfterConcurrentRace(message));
        }
    }

    private void persistNonRetryableFailure(
            WorkflowTaskDispatchMessage message,
            String errorCode,
            String errorMessage
    ) {
        String logicalOperationId = message.logicalOperationId();
        Optional<WorkflowStepReceipt> existing = receiptRepository.findByLogicalOperationId(logicalOperationId);
        if (existing.isPresent()) {
            WorkflowStepReceipt receipt = existing.orElseThrow();
            replayExistingReceipt(message, receipt);
            return;
        }
        Instant now = clock.instant();
        WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                logicalOperationId,
                message.operation(),
                message.phase(),
                WorkflowSignalOutcome.FAILED,
                null,
                WorkflowFailureClassification.NON_RETRYABLE,
                errorCode,
                errorMessage,
                now
        );
        boolean inserted = receiptRepository.saveIfAbsent(receipt);
        if (!inserted) {
            throw new ConcurrentReceiptRaceException();
        }
        WorkflowTaskOutcomeEvent outcome = outcomeFromReceipt(message, receipt, now);
        String executionId = message.executionId();
        publishOutcome(executionId, outcome);
    }

    private void emitRetryableFailure(WorkflowTaskDispatchMessage message, String errorCode, String errorMessage) {
        transaction.executeWithoutResult(status -> {
            Instant now = clock.instant();
            UUID randomId = UUID.randomUUID();
            String messageId = randomId.toString();
            String executionId = message.executionId();
            WorkflowTaskOutcomeMessage outcomeMessage = new WorkflowTaskOutcomeMessage(
                    messageId,
                    executionId,
                    message.nodeId(),
                    message.logicalOperationId(),
                    message.attemptId(),
                    message.attempt(),
                    message.phase(),
                    WorkflowSignalOutcome.FAILED,
                    null,
                    message.payloadVersion(),
                    message.callerScope(),
                    WorkflowFailureClassification.RETRYABLE,
                    errorCode,
                    errorMessage,
                    now
            );
            WorkflowTaskOutcomeEvent event = WorkflowTaskOutcomeEvent.fromMessage(outcomeMessage);
            publishOutcome(executionId, event);
        });
    }

    private String invokeHandler(WorkflowStepHandler<?, ?> handler, WorkflowTaskDispatchMessage message, StepCall call) {
        if (message.phase() == WorkflowPhase.COMPENSATION) {
            if (!(handler instanceof CompensableStepHandler<?, ?, ?> compensable)) {
                throw new StepContractException("Handler is not compensable: " + message.operation());
            }
            return invokeCompensation(compensable, message, call);
        }
        return invokeForward(handler, message, call);
    }

    private <Q, R> String invokeForward(
            WorkflowStepHandler<Q, R> handler,
            WorkflowTaskDispatchMessage message,
            StepCall call
    ) {
        WorkflowStepDescriptor<Q, R, ?> descriptor = handler.descriptor();
        Class<Q> requestType = descriptor.operation().requestType();
        String payloadJson = message.payloadJson();
        Q request = payloadCodec.readTyped(payloadJson, requestType);
        R response = handler.invoke(request, call);
        if (response == null) {
            throw new StepContractException("Workflow step handler returned null response for " + message.operation());
        }
        return payloadCodec.writeTyped(response);
    }

    private <Q, R, C> String invokeCompensation(
            CompensableStepHandler<Q, R, C> handler,
            WorkflowTaskDispatchMessage message,
            StepCall call
    ) {
        WorkflowStepDescriptor<Q, R, C> descriptor = handler.descriptor();
        DescriptorCompensation<Q, R, C> compensation = descriptor.compensation();
        if (!(compensation instanceof DescriptorCompensation.Compensable<Q, R, C> compensable)) {
            throw new StepContractException("Descriptor lacks compensation metadata: " + message.operation());
        }
        Class<C> undoType = compensable.inputType();
        String payloadJson = message.payloadJson();
        C undoPayload = payloadCodec.readTyped(payloadJson, undoType);
        handler.compensate(undoPayload, call);
        return payloadCodec.writeTyped(WorkflowUnit.INSTANCE);
    }

    private WorkflowStepHandler<?, ?> resolveHandler(String operation, WorkflowPhase phase) {
        if (phase == WorkflowPhase.COMPENSATION) {
            return compensationHandlers.get(operation);
        }
        return forwardHandlers.get(operation);
    }

    private void publishOutcome(String executionId, WorkflowTaskOutcomeEvent outcome) {
        List<Event> events = List.of(outcome);
        domainEventProducer.produce(moduleName, executionId, events);
    }

    private static WorkflowTaskOutcomeEvent outcomeFromReceipt(
            WorkflowTaskDispatchMessage message,
            WorkflowStepReceipt receipt,
            Instant occurredAt
    ) {
        UUID randomId = UUID.randomUUID();
        String messageId = randomId.toString();
        WorkflowTaskOutcomeMessage outcomeMessage = new WorkflowTaskOutcomeMessage(
                messageId,
                message.executionId(),
                message.nodeId(),
                message.logicalOperationId(),
                message.attemptId(),
                message.attempt(),
                message.phase(),
                receipt.outcome(),
                receipt.payloadJson(),
                message.payloadVersion(),
                message.callerScope(),
                receipt.failureClassification(),
                receipt.errorCode(),
                receipt.errorMessage(),
                occurredAt
        );
        return WorkflowTaskOutcomeEvent.fromMessage(outcomeMessage);
    }

    private static StepCall toStepCall(WorkflowTaskDispatchMessage message) {
        return new StepCall(
                message.callerScope(),
                message.executionId(),
                message.nodeId(),
                message.logicalOperationId(),
                message.attemptId(),
                message.attempt(),
                message.phase(),
                message.definitionName(),
                message.definitionVersion(),
                message.payloadVersion()
        );
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    private static final class ConcurrentReceiptRaceException extends RuntimeException {
    }

    private static final class StepContractException extends IllegalStateException {

        private StepContractException(String message) {
            super(message);
        }
    }
}
