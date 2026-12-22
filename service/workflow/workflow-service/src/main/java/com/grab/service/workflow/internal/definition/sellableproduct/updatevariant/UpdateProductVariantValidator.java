package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.workflow.internal.definition.sellableproduct.shared.SellableProductInputRules;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class UpdateProductVariantValidator {

    static final int MAX_BATCH_SIZE = 100;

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
        SellableProductInputRules.validateBarcode(input.barcode(), "barcode");
        validatePrice(input.price());
        validateInventoryLines(input.inventoryLines());
        validateChannelChanges(input.publishSalesChannelIds(), input.unpublishSalesChannelIds());
    }

    private static void validateChannelChanges(
            List<String> publishSalesChannelIds,
            List<String> unpublishSalesChannelIds
    ) {
        Set<String> publishSet = validateChannelList(publishSalesChannelIds, "publishSalesChannelIds");
        Set<String> unpublishSet = validateChannelList(unpublishSalesChannelIds, "unpublishSalesChannelIds");
        for (String channelId : publishSet) {
            if (unpublishSet.contains(channelId)) {
                throw new IllegalArgumentException("Channel cannot be both published and unpublished: " + channelId);
            }
        }
    }

    private static Set<String> validateChannelList(List<String> channelIds, String fieldName) {
        if (channelIds == null) {
            return Set.of();
        }
        requireBatchLimit(channelIds.size(), fieldName);
        Set<String> seen = new HashSet<>();
        for (String channelId : channelIds) {
            String trimmed = requireNonBlank(channelId, fieldName + "[]").trim();
            boolean added = seen.add(trimmed);
            if (!added) {
                throw new IllegalArgumentException("Duplicate channel in " + fieldName + ": " + trimmed);
            }
        }
        return seen;
    }

    private static void validatePrice(UpdateProductVariantInput.PriceInput price) {
        if (price == null) {
            return;
        }
        requireNonBlank(price.currencyCode(), "price.currencyCode");
        SellableProductInputRules.validatePositivePrice(price.amount(), "price.amount");
        Integer minQuantity = price.minQuantity();
        Integer maxQuantity = price.maxQuantity();
        if (minQuantity != null && minQuantity < 1) {
            throw new IllegalArgumentException("price.minQuantity must be at least 1");
        }
        if (maxQuantity != null && maxQuantity < 1) {
            throw new IllegalArgumentException("price.maxQuantity must be at least 1");
        }
        if (minQuantity != null && maxQuantity != null && minQuantity > maxQuantity) {
            throw new IllegalArgumentException("price.minQuantity must not exceed maxQuantity");
        }
        List<PriceRuleInput> rules = price.rules();
        if (rules != null) {
            requireBatchLimit(rules.size(), "price.rules");
            for (PriceRuleInput rule : rules) {
                if (rule == null) {
                    throw new IllegalArgumentException("price.rules must not contain null entries");
                }
                requireNonBlank(rule.attribute(), "price.rules[].attribute");
                requireNonBlank(rule.value(), "price.rules[].value");
            }
        }
    }

    private static void validateInventoryLines(List<InventorySyncLineInput> inventoryLines) {
        if (inventoryLines == null) {
            return;
        }
        requireBatchLimit(inventoryLines.size(), "inventoryLines");
        Set<String> seenCreateLocations = new HashSet<>();
        Set<String> seenAdjustItemIds = new HashSet<>();
        Set<String> seenUpsertLocations = new HashSet<>();
        for (InventorySyncLineInput line : inventoryLines) {
            if (line == null) {
                throw new IllegalArgumentException("inventoryLines must not contain null entries");
            }
            String op = requireNonBlank(line.op(), "inventoryLines[].op");
            if ("CREATE".equalsIgnoreCase(op)) {
                String locationId = requireNonBlank(line.locationId(), "inventoryLines[].locationId");
                boolean added = seenCreateLocations.add(locationId);
                if (!added) {
                    throw new IllegalArgumentException("Duplicate inventory CREATE line for location: " + locationId);
                }
                InventorySyncLineInput.CreateInventoryInput create = line.create();
                if (create == null || create.initialQuantity() < 0) {
                    throw new IllegalArgumentException("inventoryLines[].create.initialQuantity must be non-negative");
                }
                requireOptionalNonNegative(create.safetyStock(), "inventoryLines[].create.safetyStock");
                requireOptionalNonNegative(create.reorderPoint(), "inventoryLines[].create.reorderPoint");
                requireOptionalNonNegative(create.reorderQuantity(), "inventoryLines[].create.reorderQuantity");
                requireOptionalNonNegative(create.maxStock(), "inventoryLines[].create.maxStock");
            } else if ("ADJUST".equalsIgnoreCase(op)) {
                String inventoryItemId = requireNonBlank(line.inventoryItemId(), "inventoryLines[].inventoryItemId");
                boolean added = seenAdjustItemIds.add(inventoryItemId);
                if (!added) {
                    throw new IllegalArgumentException("Duplicate inventory ADJUST line for item: " + inventoryItemId);
                }
                InventorySyncLineInput.AdjustInventoryInput adjust = line.adjust();
                if (adjust == null || adjust.newOnHandQuantity() < 0) {
                    throw new IllegalArgumentException("inventoryLines[].adjust.newOnHandQuantity must be non-negative");
                }
            } else if ("UPSERT".equalsIgnoreCase(op)) {
                String locationId = requireNonBlank(line.locationId(), "inventoryLines[].locationId");
                boolean added = seenUpsertLocations.add(locationId);
                if (!added) {
                    throw new IllegalArgumentException("Duplicate inventory UPSERT line for location: " + locationId);
                }
                InventorySyncLineInput.AdjustInventoryInput adjust = line.adjust();
                if (adjust == null || adjust.newOnHandQuantity() < 0) {
                    throw new IllegalArgumentException("inventoryLines[].adjust.newOnHandQuantity must be non-negative");
                }
            } else {
                throw new IllegalArgumentException("Unsupported inventory line op: " + op);
            }
        }
    }

    private static void requireBatchLimit(int size, String fieldName) {
        if (size > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException(fieldName + " exceeds max batch size of " + MAX_BATCH_SIZE);
        }
    }

    private static void requireOptionalNonNegative(Integer value, String fieldName) {
        if (value != null && value < 0) {
            throw new IllegalArgumentException(fieldName + " must be non-negative");
        }
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}
