package com.grab.workflow.infrastructure.participant;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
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
            if (forward.put(forwardOp, handler) != null) {
                throw new IllegalArgumentException("Duplicate forward workflow step handler for " + forwardOp);
            }
            if (handler instanceof CompensableStepHandler<?, ?, ?> compensable
                    && descriptor.compensation() instanceof DescriptorCompensation.Compensable<?, ?, ?> comp) {
                String compOp = comp.operation();
                if (compensation.put(compOp, compensable) != null) {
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

    public boolean owns(String operation, WorkflowPhase phase) {
        return resolveHandler(operation, phase) != null;
    }

    public boolean handle(WorkflowTaskDispatchEvent event) {
        Objects.requireNonNull(event, "event");
        WorkflowTaskDispatchMessage message = event.toMessage();
        WorkflowStepHandler<?, ?> handler = resolveHandler(message.operation(), message.phase());
        if (handler == null) {
            return false;
        }
        StepCall call = toStepCall(message);
        try {
            transaction.executeWithoutResult(status -> executeAtomically(message, handler, call));
        } catch (ConcurrentReceiptRaceException race) {
            transaction.executeWithoutResult(status -> replayAfterConcurrentRace(message));
        } catch (DomainException domainException) {
            MessageSource source = domainException.getMessageSource();
            String errorCode = source != null ? source.code() : "workflow.participant.domain_error";
            String errorMessage = domainException.getMessage();
            recordAndEmitNonRetryableFailure(message, errorCode, errorMessage);
        } catch (IllegalArgumentException | SecurityException validationException) {
            String errorCode = validationException instanceof SecurityException
                    ? "workflow.participant.access_denied"
                    : "workflow.participant.invalid_request";
            recordAndEmitNonRetryableFailure(message, errorCode, validationException.getMessage());
        } catch (RuntimeException transientException) {
            log.warn(
                    "Transient failure executing workflow step module={} op={} logicalOpId={}",
                    moduleName,
                    message.operation(),
                    message.logicalOperationId(),
                    transientException
            );
            emitRetryableFailure(message, "workflow.participant.transient_error", transientException.getMessage());
        }
        return true;
    }

    private void executeAtomically(
            WorkflowTaskDispatchMessage message,
            WorkflowStepHandler<?, ?> handler,
            StepCall call
    ) {
        Optional<WorkflowStepReceipt> existing = receiptRepository.findByLogicalOperationId(message.logicalOperationId());
        if (existing.isPresent()) {
            replayExistingReceipt(message, existing.orElseThrow());
            return;
        }
        String resultJson = invokeHandler(handler, message, call);
        Instant now = clock.instant();
        WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                message.logicalOperationId(),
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
        publishOutcome(message.executionId(), outcome);
    }

    private void replayAfterConcurrentRace(WorkflowTaskDispatchMessage message) {
        WorkflowStepReceipt winner = receiptRepository.findByLogicalOperationId(message.logicalOperationId())
                .orElseThrow(() -> new IllegalStateException(
                        "Concurrent workflow step receipt disappeared for " + message.logicalOperationId()
                ));
        replayExistingReceipt(message, winner);
    }

    private void replayExistingReceipt(WorkflowTaskDispatchMessage message, WorkflowStepReceipt receipt) {
        Instant now = clock.instant();
        WorkflowTaskOutcomeEvent replayed = outcomeFromReceipt(message, receipt, now);
        publishOutcome(message.executionId(), replayed);
    }

    private void recordAndEmitNonRetryableFailure(
            WorkflowTaskDispatchMessage message,
            String errorCode,
            String errorMessage
    ) {
        transaction.executeWithoutResult(status -> {
            Optional<WorkflowStepReceipt> existing = receiptRepository.findByLogicalOperationId(message.logicalOperationId());
            if (existing.isPresent()) {
                replayExistingReceipt(message, existing.orElseThrow());
                return;
            }
            Instant now = clock.instant();
            WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                    message.logicalOperationId(),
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
                WorkflowStepReceipt winner = receiptRepository.findByLogicalOperationId(message.logicalOperationId())
                        .orElseThrow();
                replayExistingReceipt(message, winner);
                return;
            }
            WorkflowTaskOutcomeEvent outcome = outcomeFromReceipt(message, receipt, now);
            publishOutcome(message.executionId(), outcome);
        });
    }

    private void emitRetryableFailure(WorkflowTaskDispatchMessage message, String errorCode, String errorMessage) {
        transaction.executeWithoutResult(status -> {
            Instant now = clock.instant();
            WorkflowTaskOutcomeMessage outcomeMessage = new WorkflowTaskOutcomeMessage(
                    UUID.randomUUID().toString(),
                    message.executionId(),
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
            publishOutcome(message.executionId(), WorkflowTaskOutcomeEvent.fromMessage(outcomeMessage));
        });
    }

    private String invokeHandler(WorkflowStepHandler<?, ?> handler, WorkflowTaskDispatchMessage message, StepCall call) {
        if (message.phase() == WorkflowPhase.COMPENSATION) {
            if (!(handler instanceof CompensableStepHandler<?, ?, ?> compensable)) {
                throw new IllegalStateException("Handler is not compensable: " + message.operation());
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
        Class<Q> requestType = handler.descriptor().operation().requestType();
        Q request = payloadCodec.readTyped(message.payloadJson(), requestType);
        R response = handler.invoke(request, call);
        if (response == null) {
            throw new IllegalStateException("Workflow step handler returned null response for " + message.operation());
        }
        return payloadCodec.writeTyped(response);
    }

    private <Q, R, C> String invokeCompensation(
            CompensableStepHandler<Q, R, C> handler,
            WorkflowTaskDispatchMessage message,
            StepCall call
    ) {
        WorkflowStepDescriptor<Q, R, C> descriptor = handler.descriptor();
        if (!(descriptor.compensation() instanceof DescriptorCompensation.Compensable<Q, R, C> compensable)) {
            throw new IllegalStateException("Descriptor lacks compensation metadata: " + message.operation());
        }
        C undoPayload = payloadCodec.readTyped(message.payloadJson(), compensable.inputType());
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
        WorkflowTaskOutcomeMessage outcomeMessage = new WorkflowTaskOutcomeMessage(
                UUID.randomUUID().toString(),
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
}
