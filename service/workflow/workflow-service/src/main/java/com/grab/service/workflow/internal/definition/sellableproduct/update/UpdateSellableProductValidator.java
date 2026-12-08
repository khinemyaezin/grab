package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;

import java.math.BigDecimal;
import java.util.List;

final class UpdateSellableProductValidator {

    static final int MAX_BATCH_SIZE = 100;

    private UpdateSellableProductValidator() {
    }

    static void validateStart(String callerScope, UpdateSellableProductInput input) {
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
        UpdateSellableProductInput.ProductInput product = input.product();
        if (product == null) {
            throw new IllegalArgumentException("product must not be null");
        }
        requireNonBlank(product.name(), "product.name");
        requireNonBlank(product.categoryId(), "product.categoryId");
        requireNonBlank(product.condition(), "product.condition");
        requireNonBlank(product.slug(), "product.slug");
        validatePricingLines(input.pricingLines());
        validateInventoryLines(input.inventoryLines());
    }

    private static void validatePricingLines(List<UpdateSellableProductInput.PricingLineInput> lines) {
        if (lines == null) {
            return;
        }
        if (lines.size() > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException("pricingLines exceeds max batch size of " + MAX_BATCH_SIZE);
        }
        for (UpdateSellableProductInput.PricingLineInput line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("pricingLines must not contain null entries");
            }
            requireNonBlank(line.sku(), "pricingLines[].sku");
            requireNonBlank(line.currencyCode(), "pricingLines[].currencyCode");
            BigDecimal amount = line.amount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("pricingLines[].amount must be non-negative");
            }
        }
    }

    private static void validateInventoryLines(List<InventorySyncLineInput> lines) {
        if (lines == null) {
            return;
        }
        if (lines.size() > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException("inventoryLines exceeds max batch size of " + MAX_BATCH_SIZE);
        }
        for (InventorySyncLineInput line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("inventoryLines must not contain null entries");
            }
            requireNonBlank(line.sku(), "inventoryLines[].sku");
            String op = requireNonBlank(line.op(), "inventoryLines[].op");
            if ("CREATE".equalsIgnoreCase(op)) {
                requireNonBlank(line.locationId(), "inventoryLines[].locationId");
                if (line.create() == null || line.create().initialQuantity() < 0) {
                    throw new IllegalArgumentException("inventoryLines[].create.initialQuantity must be non-negative");
                }
            } else if ("ADJUST".equalsIgnoreCase(op)) {
                requireNonBlank(line.inventoryItemId(), "inventoryLines[].inventoryItemId");
                if (line.adjust() == null || line.adjust().newOnHandQuantity() < 0) {
                    throw new IllegalArgumentException("inventoryLines[].adjust.newOnHandQuantity must be non-negative");
                }
            } else {
                throw new IllegalArgumentException("Unsupported inventory line op: " + op);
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
