package com.grab.service.workflow.internal.definition.sellableproduct.shared;

import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import io.workflow.domain.core.exception.WorkflowMappingException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class VariantSkuResolver {

    private VariantSkuResolver() {
    }

    public static Map<String, String> indexVariantIdsBySku(List<ResolvedVariant> variants) {
        Map<String, String> bySku = new LinkedHashMap<>();
        if (variants == null) {
            return bySku;
        }
        for (ResolvedVariant variant : variants) {
            String rawSku = variant.sku();
            String sku = rawSku == null ? null : rawSku.trim();
            String variantId = variant.variantId();
            bySku.put(sku, variantId);
        }
        return bySku;
    }

    public static String requireVariantId(Map<String, String> variantIdsBySku, String sku) {
        String normalizedSku = sku == null ? null : sku.trim();
        String variantId = variantIdsBySku.get(normalizedSku);
        if (variantId == null || variantId.isBlank()) {
            throw new WorkflowMappingException("Resolved variantId not found for SKU: " + normalizedSku);
        }
        return variantId;
    }
}
