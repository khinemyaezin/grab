package com.grab.service.contract.event.workflow.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RepublishTargetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.util.List;

public final class UpdateSellableProductStepDescriptors {

    public static final String WORKFLOW_NAME = "update-sellable-product";
    public static final int WORKFLOW_VERSION = SharedSellableProductStepDescriptors.WORKFLOW_VERSION;
    public static final int PAYLOAD_VERSION = SharedSellableProductStepDescriptors.PAYLOAD_VERSION;

    public static final String OP_ASSERT_PRODUCT_UPDATABLE = "catalog.assert-product-updatable";
    public static final String OP_UPDATE_PRODUCT = "catalog.update-product";
    public static final String OP_RESTORE_PRODUCT_SNAPSHOT = "catalog.restore-product-snapshot";
    public static final String OP_UNPUBLISH_TARGETS_FORWARD = "catalog.unpublish-targets-forward";
    public static final String OP_REPUBLISH_TARGETS = "catalog.republish-targets";
    public static final String OP_FINALIZE_REMOVED_VARIANTS = "catalog.finalize-removed-variants";

    public static final WorkflowStepDescriptor<AssertProductUpdatableStepRequest, AssertProductUpdatableStepResult, Void> ASSERT_PRODUCT_UPDATABLE =
            WorkflowStepDescriptor.assertion(
                    OP_ASSERT_PRODUCT_UPDATABLE,
                    AssertProductUpdatableStepRequest.class,
                    AssertProductUpdatableStepResult.class
            );

    public static final WorkflowStepDescriptor<UpdateProductStepRequest, UpdateProductStepResult, RestoreProductSnapshotUndo> UPDATE_PRODUCT =
            WorkflowStepDescriptor.compensable(
                    OP_UPDATE_PRODUCT,
                    UpdateProductStepRequest.class,
                    UpdateProductStepResult.class,
                    OP_RESTORE_PRODUCT_SNAPSHOT,
                    RestoreProductSnapshotUndo.class,
                    UpdateSellableProductStepDescriptors::toRestoreProductSnapshotUndo
            );

    public static final WorkflowStepDescriptor<UnpublishTargetsStepRequest, UnpublishTargetsStepResult, RepublishTargetsUndo> UNPUBLISH_TARGETS =
            WorkflowStepDescriptor.compensable(
                    OP_UNPUBLISH_TARGETS_FORWARD,
                    UnpublishTargetsStepRequest.class,
                    UnpublishTargetsStepResult.class,
                    OP_REPUBLISH_TARGETS,
                    RepublishTargetsUndo.class,
                    UpdateSellableProductStepDescriptors::toRepublishTargetsUndo
            );

    public static final WorkflowStepDescriptor<FinalizeRemovedVariantsStepRequest, WorkflowUnit, Void> FINALIZE_REMOVED_VARIANTS =
            WorkflowStepDescriptor.irreversible(
                    OP_FINALIZE_REMOVED_VARIANTS,
                    FinalizeRemovedVariantsStepRequest.class,
                    WorkflowUnit.class
            );

    private UpdateSellableProductStepDescriptors() {
    }

    private static RestoreProductSnapshotUndo toRestoreProductSnapshotUndo(
            UpdateProductStepRequest request,
            UpdateProductStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = result.productId();
        String expectedName = result.name();
        String expectedCategoryId = result.categoryId();
        String expectedSlug = result.slug();
        ProductBeforeSnapshotPayload snapshot = result.beforeSnapshot();
        return new RestoreProductSnapshotUndo(
                merchantId,
                productId,
                expectedName,
                expectedCategoryId,
                expectedSlug,
                snapshot
        );
    }

    private static RepublishTargetsUndo toRepublishTargetsUndo(
            UnpublishTargetsStepRequest request,
            UnpublishTargetsStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = request.productId();
        List<PublishedTarget> rawTargets = result.unpublishedTargets();
        List<PublishedTarget> targets = rawTargets == null ? List.of() : List.copyOf(rawTargets);
        return new RepublishTargetsUndo(merchantId, productId, targets);
    }
}
