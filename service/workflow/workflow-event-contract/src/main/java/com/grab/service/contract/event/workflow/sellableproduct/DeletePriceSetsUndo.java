package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record DeletePriceSetsUndo(
        String merchantId,
        List<String> priceSetIds
) {}
