package com.inventory.adapter.persistence.outbox;

import com.grab.workflow.infrastructure.participant.JpaWorkflowStepReceiptEntity;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_step_receipt", indexes = {
        @Index(name = "idx_inventory_workflow_step_receipt_recorded", columnList = "recorded_at")
})
public class InventoryWorkflowStepReceiptEntity extends JpaWorkflowStepReceiptEntity {

    protected InventoryWorkflowStepReceiptEntity() {
    }

    public static InventoryWorkflowStepReceiptEntity from(WorkflowStepReceipt receipt) {
        InventoryWorkflowStepReceiptEntity entity = new InventoryWorkflowStepReceiptEntity();
        entity.populate(receipt);
        return entity;
    }
}
