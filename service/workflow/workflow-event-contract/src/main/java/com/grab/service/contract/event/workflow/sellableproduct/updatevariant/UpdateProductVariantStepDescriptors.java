package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

public final class UpdateProductVariantStepDescriptors {

    public static final String WORKFLOW_NAME = "update-product-variant";
    public static final int WORKFLOW_VERSION = SharedSellableProductStepDescriptors.WORKFLOW_VERSION;
    public static final int PAYLOAD_VERSION = SharedSellableProductStepDescriptors.PAYLOAD_VERSION;

    public static final String OP_UPDATE_VARIANT = "catalog.update-variant";

    public static final WorkflowStepDescriptor<UpdateVariantStepRequest, UpdateVariantStepResult, Void> UPDATE_VARIANT =
            WorkflowStepDescriptor.irreversible(
                    OP_UPDATE_VARIANT,
                    UpdateVariantStepRequest.class,
                    UpdateVariantStepResult.class
            );

    private UpdateProductVariantStepDescriptors() {
    }
}
