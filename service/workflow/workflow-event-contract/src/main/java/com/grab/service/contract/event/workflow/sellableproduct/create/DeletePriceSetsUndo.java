package com.grab.service.contract.event.workflow.sellableproduct.create;

import java.util.List;

public record DeletePriceSetsUndo(
        String merchantId,
        List<String> priceSetIds
) {}
