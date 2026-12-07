package com.pricing.adapter.persistence.outbox;

import com.grab.workflow.infrastructure.participant.JpaWorkflowStepReceiptEntity;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_step_receipt", indexes = {
        @Index(name = "idx_pricing_workflow_step_receipt_recorded", columnList = "recorded_at")
})
public class PricingWorkflowStepReceiptEntity extends JpaWorkflowStepReceiptEntity {

    protected PricingWorkflowStepReceiptEntity() {
    }

    public static PricingWorkflowStepReceiptEntity from(WorkflowStepReceipt receipt) {
        PricingWorkflowStepReceiptEntity entity = new PricingWorkflowStepReceiptEntity();
        entity.populate(receipt);
        return entity;
    }
}
