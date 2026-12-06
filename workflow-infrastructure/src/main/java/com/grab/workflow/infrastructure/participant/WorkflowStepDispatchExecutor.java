package com.grab.workflow.infrastructure.participant;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.workflow.TaskCompensationMode;
import com.grab.framework.workflow.WorkflowFailureClassification;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowSignalOutcome;
import com.grab.framework.workflow.WorkflowStepDescriptor;
import com.grab.framework.workflow.WorkflowTaskDispatchEvent;
import com.grab.framework.workflow.WorkflowTaskOutcomeEvent;
import com.grab.framework.workflow.WorkflowUnit;
import com.grab.framework.workflow.participant.StepCall;
import com.grab.framework.workflow.participant.WorkflowStepHandler;
import com.grab.framework.workflow.participant.WorkflowStepReceipt;
import com.grab.framework.workflow.participant.WorkflowStepReceiptStore;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class WorkflowStepDispatchExecutor {

    private static final Logger log = Loggers.getLogger(WorkflowStepDispatchExecutor.class);

    private final String moduleName;
    private final Map<String, WorkflowStepHandler<?, ?, ?>> forwardHandlers;
    private final Map<String, WorkflowStepHandler<?, ?, ?>> compensationHandlers;
    private final TransactionTemplate transaction;
    private final WorkflowStepReceiptStore receiptStore;
    private final DomainEventProducer domainEventProducer;
    private final WorkflowPayloadCodec payloadCodec;
    private final Clock clock;

    public WorkflowStepDispatchExecutor(
            String moduleName,
            List<WorkflowStepHandler<?, ?, ?>> handlers,
            PlatformTransactionManager transactionManager,
            WorkflowStepReceiptStore receiptStore,
            DomainEventProducer domainEventProducer,
            WorkflowPayloadCodec payloadCodec,
            Clock clock
    ) {
        this.moduleName = requireText(moduleName, "moduleName");
        Objects.requireNonNull(handlers, "handlers");
        Objects.requireNonNull(transactionManager, "transactionManager");
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.receiptStore = Objects.requireNonNull(receiptStore, "receiptStore");
        this.domainEventProducer = Objects.requireNonNull(domainEventProducer, "domainEventProducer");
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
        this.clock = Objects.requireNonNull(clock, "clock");

        Map<String, WorkflowStepHandler<?, ?, ?>> forward = new LinkedHashMap<>();
        Map<String, WorkflowStepHandler<?, ?, ?>> compensation = new LinkedHashMap<>();
        for (WorkflowStepHandler<?, ?, ?> handler : handlers) {
            Objects.requireNonNull(handler, "handler");
            WorkflowStepDescriptor<?, ?, ?> descriptor = Objects.requireNonNull(handler.descriptor(), "descriptor");
            String forwardOp = descriptor.operation().name();
            if (forward.put(forwardOp, handler) != null) {
                throw new IllegalArgumentException("Duplicate forward workflow step handler for " + forwardOp);
            }
            if (descriptor.compensationMode() == TaskCompensationMode.COMPENSATED) {
                String compOp = descriptor.compensationOperation().orElseThrow();
                if (compensation.put(compOp, handler) != null) {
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
        WorkflowStepHandler<?, ?, ?> handler = resolveHandler(event.operation(), event.phase());
        if (handler == null) {
            return false;
        }
        String requestFingerprint = computeRequestFingerprint(event);
        StepCall call = toStepCall(event);
        try {
            transaction.executeWithoutResult(status -> executeAtomically(event, handler, call, requestFingerprint));
        } catch (ConcurrentReceiptRaceException race) {
            transaction.executeWithoutResult(status -> replayAfterConcurrentRace(event, requestFingerprint));
        } catch (DomainException domainException) {
            MessageSource source = domainException.getMessageSource();
            String errorCode = source != null ? source.code() : "workflow.participant.domain_error";
            String errorMessage = domainException.getMessage();
            recordAndEmitNonRetryableFailure(event, requestFingerprint, errorCode, errorMessage);
        } catch (IllegalArgumentException | SecurityException validationException) {
            String errorCode = validationException instanceof SecurityException
                    ? "workflow.participant.access_denied"
                    : "workflow.participant.invalid_request";
            recordAndEmitNonRetryableFailure(event, requestFingerprint, errorCode, validationException.getMessage());
        } catch (RuntimeException transientException) {
            log.warn(
                    "Transient failure executing workflow step module={} op={} logicalOpId={}",
                    moduleName,
                    event.operation(),
                    event.logicalOperationId(),
                    transientException
            );
            emitRetryableFailure(event, "workflow.participant.transient_error", transientException.getMessage());
        }
        return true;
    }

    private void executeAtomically(
            WorkflowTaskDispatchEvent event,
            WorkflowStepHandler<?, ?, ?> handler,
            StepCall call,
            String requestFingerprint
    ) {
        Optional<WorkflowStepReceipt> existing = receiptStore.findByLogicalOperationId(event.logicalOperationId());
        if (existing.isPresent()) {
            replayExistingReceipt(event, existing.orElseThrow(), requestFingerprint);
            return;
        }
        String resultJson = invokeTyped(handler, event, call);
        Instant now = clock.instant();
        WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                event.logicalOperationId(),
                event.operation(),
                event.phase(),
                requestFingerprint,
                WorkflowSignalOutcome.SUCCEEDED,
                resultJson,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                now
        );
        boolean inserted = receiptStore.saveIfAbsent(receipt);
        if (!inserted) {
            throw new ConcurrentReceiptRaceException();
        }
        WorkflowTaskOutcomeEvent outcome = outcomeFromReceipt(event, receipt, now);
        publishOutcome(event.executionId(), outcome);
    }

    private void replayAfterConcurrentRace(WorkflowTaskDispatchEvent event, String requestFingerprint) {
        WorkflowStepReceipt winner = receiptStore.findByLogicalOperationId(event.logicalOperationId())
                .orElseThrow(() -> new IllegalStateException(
                        "Concurrent workflow step receipt disappeared for " + event.logicalOperationId()
                ));
        replayExistingReceipt(event, winner, requestFingerprint);
    }

    private void replayExistingReceipt(
            WorkflowTaskDispatchEvent event,
            WorkflowStepReceipt receipt,
            String requestFingerprint
    ) {
        Instant now = clock.instant();
        if (!receipt.requestFingerprint().equals(requestFingerprint)) {
            WorkflowTaskOutcomeEvent conflict = new WorkflowTaskOutcomeEvent(
                    UUID.randomUUID().toString(),
                    event.executionId(),
                    event.nodeId(),
                    event.logicalOperationId(),
                    event.attemptId(),
                    event.attempt(),
                    event.phase(),
                    WorkflowSignalOutcome.FAILED,
                    null,
                    event.payloadVersion(),
                    event.callerScope(),
                    WorkflowFailureClassification.NON_RETRYABLE,
                    "workflow.participant.idempotency_conflict",
                    "Logical operation ID reused with different request payload",
                    now
            );
            publishOutcome(event.executionId(), conflict);
            return;
        }
        WorkflowTaskOutcomeEvent replayed = outcomeFromReceipt(event, receipt, now);
        publishOutcome(event.executionId(), replayed);
    }

    private void recordAndEmitNonRetryableFailure(
            WorkflowTaskDispatchEvent event,
            String requestFingerprint,
            String errorCode,
            String errorMessage
    ) {
        transaction.executeWithoutResult(status -> {
            Optional<WorkflowStepReceipt> existing = receiptStore.findByLogicalOperationId(event.logicalOperationId());
            if (existing.isPresent()) {
                replayExistingReceipt(event, existing.orElseThrow(), requestFingerprint);
                return;
            }
            Instant now = clock.instant();
            WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                    event.logicalOperationId(),
                    event.operation(),
                    event.phase(),
                    requestFingerprint,
                    WorkflowSignalOutcome.FAILED,
                    null,
                    WorkflowFailureClassification.NON_RETRYABLE,
                    errorCode,
                    errorMessage,
                    now
            );
            boolean inserted = receiptStore.saveIfAbsent(receipt);
            if (!inserted) {
                WorkflowStepReceipt winner = receiptStore.findByLogicalOperationId(event.logicalOperationId())
                        .orElseThrow();
                replayExistingReceipt(event, winner, requestFingerprint);
                return;
            }
            WorkflowTaskOutcomeEvent outcome = outcomeFromReceipt(event, receipt, now);
            publishOutcome(event.executionId(), outcome);
        });
    }

    private void emitRetryableFailure(WorkflowTaskDispatchEvent event, String errorCode, String errorMessage) {
        transaction.executeWithoutResult(status -> {
            Instant now = clock.instant();
            WorkflowTaskOutcomeEvent outcome = new WorkflowTaskOutcomeEvent(
                    UUID.randomUUID().toString(),
                    event.executionId(),
                    event.nodeId(),
                    event.logicalOperationId(),
                    event.attemptId(),
                    event.attempt(),
                    event.phase(),
                    WorkflowSignalOutcome.FAILED,
                    null,
                    event.payloadVersion(),
                    event.callerScope(),
                    WorkflowFailureClassification.RETRYABLE,
                    errorCode,
                    errorMessage,
                    now
            );
            publishOutcome(event.executionId(), outcome);
        });
    }

    private <Q, R, C> String invokeTyped(
            WorkflowStepHandler<Q, R, C> handler,
            WorkflowTaskDispatchEvent event,
            StepCall call
    ) {
        WorkflowStepDescriptor<Q, R, C> descriptor = handler.descriptor();
        if (event.phase() == WorkflowPhase.COMPENSATION) {
            Class<C> compInputType = descriptor.compensationInputType().orElseThrow(
                    () -> new IllegalStateException("Descriptor lacks compensation input type: " + event.operation())
            );
            C undoPayload = payloadCodec.readTyped(event.payloadJson(), compInputType);
            handler.compensate(undoPayload, call);
            return payloadCodec.writeTyped(WorkflowUnit.INSTANCE);
        }
        Class<Q> requestType = descriptor.operation().requestType();
        Q request = payloadCodec.readTyped(event.payloadJson(), requestType);
        R response = handler.invoke(request, call);
        if (response == null) {
            throw new IllegalStateException("Workflow step handler returned null response for " + event.operation());
        }
        return payloadCodec.writeTyped(response);
    }

    private WorkflowStepHandler<?, ?, ?> resolveHandler(String operation, WorkflowPhase phase) {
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
            WorkflowTaskDispatchEvent event,
            WorkflowStepReceipt receipt,
            Instant occurredAt
    ) {
        return new WorkflowTaskOutcomeEvent(
                UUID.randomUUID().toString(),
                event.executionId(),
                event.nodeId(),
                event.logicalOperationId(),
                event.attemptId(),
                event.attempt(),
                event.phase(),
                receipt.outcome(),
                receipt.payloadJson(),
                event.payloadVersion(),
                event.callerScope(),
                receipt.failureClassification(),
                receipt.errorCode(),
                receipt.errorMessage(),
                occurredAt
        );
    }

    private static StepCall toStepCall(WorkflowTaskDispatchEvent event) {
        return new StepCall(
                event.callerScope(),
                event.executionId(),
                event.nodeId(),
                event.logicalOperationId(),
                event.attemptId(),
                event.attempt(),
                event.phase(),
                event.definitionName(),
                event.definitionVersion(),
                event.payloadVersion()
        );
    }

    private static String computeRequestFingerprint(WorkflowTaskDispatchEvent event) {
        String canonical = event.operation()
                + "|" + event.phase().name()
                + "|" + event.payloadVersion()
                + "|" + event.callerScope()
                + "|" + event.payloadJson();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = canonical.getBytes(StandardCharsets.UTF_8);
            byte[] hash = digest.digest(bytes);
            HexFormat hex = HexFormat.of();
            return hex.formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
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
