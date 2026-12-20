package com.catalog.adapter.persistence.outbox;

import com.grab.workflow.infrastructure.participant.JpaWorkflowStepReceiptEntity;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_step_receipt", indexes = {
        @Index(name = "idx_catalog_workflow_step_receipt_recorded", columnList = "recorded_at")
})
public class CatalogWorkflowStepReceiptEntity extends JpaWorkflowStepReceiptEntity {

    protected CatalogWorkflowStepReceiptEntity() {
    }

    public static CatalogWorkflowStepReceiptEntity from(WorkflowStepReceipt receipt) {
        CatalogWorkflowStepReceiptEntity entity = new CatalogWorkflowStepReceiptEntity();
        entity.populate(receipt);
        return entity;
    }
}
