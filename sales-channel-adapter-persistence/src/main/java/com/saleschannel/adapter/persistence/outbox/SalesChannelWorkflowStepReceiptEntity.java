package com.saleschannel.adapter.persistence.outbox;

import com.grab.workflow.infrastructure.participant.JpaWorkflowStepReceiptEntity;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_step_receipt", indexes = {
        @Index(name = "idx_saleschannel_workflow_step_receipt_recorded", columnList = "recorded_at")
})
public class SalesChannelWorkflowStepReceiptEntity extends JpaWorkflowStepReceiptEntity {

    protected SalesChannelWorkflowStepReceiptEntity() {
    }

    public static SalesChannelWorkflowStepReceiptEntity from(WorkflowStepReceipt receipt) {
        SalesChannelWorkflowStepReceiptEntity entity = new SalesChannelWorkflowStepReceiptEntity();
        entity.populate(receipt);
        return entity;
    }
}
