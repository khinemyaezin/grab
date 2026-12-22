package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

public final class UpdateProductVariantStepDescriptors {

    public static final String WORKFLOW_NAME = "update-product-variant";
    public static final int WORKFLOW_VERSION = SharedSellableProductStepDescriptors.WORKFLOW_VERSION;
    public static final int PAYLOAD_VERSION = SharedSellableProductStepDescriptors.PAYLOAD_VERSION;

    public static final String OP_ASSERT_VARIANT_UPDATABLE = "catalog.assert-variant-updatable";
    public static final String OP_UPDATE_VARIANT = "catalog.update-variant";
    public static final String OP_RESTORE_VARIANT = "catalog.restore-variant";

    public static final WorkflowStepDescriptor<AssertVariantUpdatableStepRequest, AssertVariantUpdatableStepResult, Void> ASSERT_VARIANT_UPDATABLE =
            WorkflowStepDescriptor.assertion(
                    OP_ASSERT_VARIANT_UPDATABLE,
                    AssertVariantUpdatableStepRequest.class,
                    AssertVariantUpdatableStepResult.class
            );

    public static final WorkflowStepDescriptor<UpdateVariantStepRequest, UpdateVariantStepResult, RestoreVariantUndo> UPDATE_VARIANT =
            WorkflowStepDescriptor.compensable(
                    OP_UPDATE_VARIANT,
                    UpdateVariantStepRequest.class,
                    UpdateVariantStepResult.class,
                    OP_RESTORE_VARIANT,
                    RestoreVariantUndo.class,
                    UpdateProductVariantStepDescriptors::toRestoreVariantUndo
            );

    private UpdateProductVariantStepDescriptors() {
    }

    private static RestoreVariantUndo toRestoreVariantUndo(
            UpdateVariantStepRequest request,
            UpdateVariantStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = result.productId();
        String variantId = result.variantId();
        String expectedCurrentSku = result.sku();
        String previousSku = result.previousSku();
        String previousBarcode = result.previousBarcode();
        boolean previousManageInventory = result.previousManageInventory();
        return new RestoreVariantUndo(
                merchantId,
                productId,
                variantId,
                expectedCurrentSku,
                previousSku,
                previousBarcode,
                previousManageInventory
        );
    }
}
