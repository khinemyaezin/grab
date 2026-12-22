package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductVariantInput(
        String merchantId,
        String actorId,
        String productId,
        String variantId,
        Long expectedProductVersion,
        Long expectedVariantVersion,
        String sku,
        String barcode,
        Boolean manageInventory,
        PriceInput price,
        List<InventorySyncLineInput> inventoryLines,
        List<String> publishSalesChannelIds,
        List<String> unpublishSalesChannelIds
) {
    public record PriceInput(
            String title,
            String currencyCode,
            BigDecimal amount,
            Integer minQuantity,
            Integer maxQuantity,
            List<PriceRuleInput> rules
    ) {
    }
}
