package com.grab.service.workflow.internal.definition.sellableproduct;

import com.grab.service.contract.event.workflow.sellableproduct.CreateProductSetStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductResult;
import io.workflow.domain.core.exception.WorkflowMappingException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class VariantSkuResolver {

    private VariantSkuResolver() {
    }

    static Map<String, String> indexVariantIdsBySku(CreateProductSetStepResult productSetResult) {
        List<CreateSellableProductResult.ResolvedVariant> variants = productSetResult.variants();
        Map<String, String> bySku = new LinkedHashMap<>();
        if (variants == null) {
            return bySku;
        }
        for (CreateSellableProductResult.ResolvedVariant variant : variants) {
            String sku = variant.sku();
            String variantId = variant.variantId();
            bySku.put(sku, variantId);
        }
        return bySku;
    }

    static String requireVariantId(Map<String, String> variantIdsBySku, String sku) {
        String variantId = variantIdsBySku.get(sku);
        if (variantId == null || variantId.isBlank()) {
            throw new WorkflowMappingException("Resolved variantId not found for SKU: " + sku);
        }
        return variantId;
    }
}
