package com.grab.workflow.infrastructure.participant;

import com.grab.framework.workflow.WorkflowFailureClassification;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowSignalOutcome;
import com.grab.framework.workflow.participant.WorkflowStepReceipt;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

import java.time.Instant;

@MappedSuperclass
public abstract class JpaWorkflowStepReceiptEntity {

    @Getter
    @Id
    @Column(name = "logical_operation_id", nullable = false, length = 256)
    private String logicalOperationId;

    @Column(name = "operation", nullable = false, length = 128)
    private String operation;

    @Enumerated(EnumType.STRING)
    @Column(name = "phase", nullable = false, length = 32)
    private WorkflowPhase phase;

    @Column(name = "request_fingerprint", nullable = false, length = 128)
    private String requestFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 32)
    private WorkflowSignalOutcome outcome;

    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_classification", nullable = false, length = 32)
    private WorkflowFailureClassification failureClassification;

    @Column(name = "error_code", length = 128)
    private String errorCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected JpaWorkflowStepReceiptEntity() {
    }

    protected final void populate(WorkflowStepReceipt receipt) {
        this.logicalOperationId = receipt.logicalOperationId();
        this.operation = receipt.operation();
        this.phase = receipt.phase();
        this.requestFingerprint = receipt.requestFingerprint();
        this.outcome = receipt.outcome();
        this.payloadJson = receipt.payloadJson();
        this.failureClassification = receipt.failureClassification();
        this.errorCode = receipt.errorCode();
        this.errorMessage = receipt.errorMessage();
        this.recordedAt = receipt.recordedAt();
    }

    public final WorkflowStepReceipt toReceipt() {
        return new WorkflowStepReceipt(
                logicalOperationId,
                operation,
                phase,
                requestFingerprint,
                outcome,
                payloadJson,
                failureClassification,
                errorCode,
                errorMessage,
                recordedAt
        );
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
