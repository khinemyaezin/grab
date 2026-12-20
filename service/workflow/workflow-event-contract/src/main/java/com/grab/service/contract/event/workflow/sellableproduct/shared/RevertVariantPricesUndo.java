package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record RevertVariantPricesUndo(
        String merchantId,
        List<UpsertVariantPricesStepResult.PriceCompensationEntry> entries
) {}
