package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;

import java.math.BigDecimal;
import java.util.List;

final class UpdateProductVariantValidator {

    private UpdateProductVariantValidator() {
    }

    static void validateStart(String callerScope, UpdateProductVariantInput input) {
        if (input == null) {
            throw new IllegalArgumentException("input must not be null");
        }
        String merchantId = requireNonBlank(input.merchantId(), "merchantId");
        requireNonBlank(callerScope, "callerScope");
        if (!callerScope.equals(merchantId)) {
            throw new WorkflowAuthorizationException("Caller scope must match input merchantId");
        }
        requireNonBlank(input.actorId(), "actorId");
        requireNonBlank(input.productId(), "productId");
        requireNonBlank(input.variantId(), "variantId");
        requireNonBlank(input.sku(), "sku");
        UpdateProductVariantInput.PriceInput price = input.price();
        if (price != null) {
            requireNonBlank(price.currencyCode(), "price.currencyCode");
            BigDecimal amount = price.amount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("price.amount must be non-negative");
            }
        }
        List<InventorySyncLineInput> inventoryLines = input.inventoryLines();
        if (inventoryLines != null) {
            for (InventorySyncLineInput line : inventoryLines) {
                if (line == null) {
                    throw new IllegalArgumentException("inventoryLines must not contain null entries");
                }
                requireNonBlank(line.op(), "inventoryLines[].op");
            }
        }
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}
