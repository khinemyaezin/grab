package com.grab.service.contract.event.workflow.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceDescriptionsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceMediaStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

public final class UpdateSellableProductStepDescriptors {

    public static final String WORKFLOW_NAME = "update-sellable-product";
    public static final int WORKFLOW_VERSION = SharedSellableProductStepDescriptors.WORKFLOW_VERSION;
    public static final int PAYLOAD_VERSION = SharedSellableProductStepDescriptors.PAYLOAD_VERSION;

    public static final String OP_ASSERT_PRODUCT_UPDATABLE = "catalog.assert-product-updatable";
    public static final String OP_UPDATE_PRODUCT = "catalog.update-product";
    public static final String OP_UPDATE_MEDIA = "catalog.update-media";
    public static final String OP_UPDATE_DESCRIPTIONS = "catalog.update-descriptions";
    public static final String OP_UPDATE_STATUS = "catalog.update-status";
    public static final String OP_UNPUBLISH_TARGETS_FORWARD = "catalog.unpublish-targets-forward";

    public static final WorkflowStepDescriptor<AssertProductUpdatableStepRequest, AssertProductUpdatableStepResult, Void> ASSERT_PRODUCT_UPDATABLE =
            WorkflowStepDescriptor.assertion(
                    OP_ASSERT_PRODUCT_UPDATABLE,
                    AssertProductUpdatableStepRequest.class,
                    AssertProductUpdatableStepResult.class
            );

    public static final WorkflowStepDescriptor<UpdateProductStepRequest, UpdateProductStepResult, Void> UPDATE_PRODUCT =
            WorkflowStepDescriptor.irreversible(
                    OP_UPDATE_PRODUCT,
                    UpdateProductStepRequest.class,
                    UpdateProductStepResult.class
            );

    public static final WorkflowStepDescriptor<ReplaceMediaStepRequest, WorkflowUnit, Void> UPDATE_MEDIA =
            WorkflowStepDescriptor.irreversible(
                    OP_UPDATE_MEDIA,
                    ReplaceMediaStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<ReplaceDescriptionsStepRequest, WorkflowUnit, Void> UPDATE_DESCRIPTIONS =
            WorkflowStepDescriptor.irreversible(
                    OP_UPDATE_DESCRIPTIONS,
                    ReplaceDescriptionsStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<ApplyStatusStepRequest, WorkflowUnit, Void> UPDATE_STATUS =
            WorkflowStepDescriptor.irreversible(
                    OP_UPDATE_STATUS,
                    ApplyStatusStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<UnpublishTargetsStepRequest, UnpublishTargetsStepResult, Void> UNPUBLISH_TARGETS_FORWARD =
            WorkflowStepDescriptor.irreversible(
                    OP_UNPUBLISH_TARGETS_FORWARD,
                    UnpublishTargetsStepRequest.class,
                    UnpublishTargetsStepResult.class
            );

    private UpdateSellableProductStepDescriptors() {
    }
}
