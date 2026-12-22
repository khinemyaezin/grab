package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.VariationInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.workflow.internal.definition.sellableproduct.shared.SellableProductInputRules;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class UpdateSellableProductValidator {

    static final int MAX_BATCH_SIZE = 100;
    private static final Set<String> ALLOWED_VARIANT_SYNC_INTENTS = Set.of(
            "LEAVE_AS_IS",
            "FULL_SYNC",
            "COLLAPSE_TO_STANDALONE"
    );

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
        SellableProductInputRules.validateConditionAndNote(product.condition(), product.conditionNote());
        validateVariantSync(product.variantSync());
        validatePricingLines(input.pricingLines());
        validateInventoryLines(input.inventoryLines());
        validatePublicationLines(input.publicationLines(), "publicationLines");
        validatePublicationLines(input.unpublishLines(), "unpublishLines");
        validateMedias(input.medias());
        validateDescriptions(input.descriptions());
    }

    private static void validateVariantSync(UpdateSellableProductInput.VariantSyncInput variantSync) {
        if (variantSync == null) {
            return;
        }
        String intent = variantSync.intent();
        if (intent != null && !intent.isBlank()) {
            String normalizedIntent = intent.trim().toUpperCase(Locale.ROOT);
            if (!ALLOWED_VARIANT_SYNC_INTENTS.contains(normalizedIntent)) {
                throw new IllegalArgumentException("Unsupported variantSync.intent: " + intent);
            }
        }
        validateOverrides(variantSync.overrides());
        validateVariantTypes(variantSync.variantTypes());
    }

    private static void validateOverrides(List<UpdateSellableProductInput.VariantOverrideInput> overrides) {
        if (overrides == null) {
            return;
        }
        requireBatchLimit(overrides.size(), "product.variantSync.overrides");
        Set<String> seenSkus = new HashSet<>();
        for (UpdateSellableProductInput.VariantOverrideInput override : overrides) {
            if (override == null) {
                throw new IllegalArgumentException("product.variantSync.overrides must not contain null entries");
            }
            if (override.sku() != null) {
                String trimmedSku = override.sku().trim();
                if (trimmedSku.isEmpty()) {
                    throw new IllegalArgumentException("product.variantSync.overrides[].sku must not be blank");
                }
                String normalizedSku = trimmedSku.toLowerCase(Locale.ROOT);
                boolean added = seenSkus.add(normalizedSku);
                if (!added) {
                    throw new IllegalArgumentException("Duplicate variant SKU: " + trimmedSku);
                }
            }
            SellableProductInputRules.validateBarcode(override.barcode(), "product.variantSync.overrides[].barcode");
            validateVariations(override.variations());
        }
    }

    private static void validateVariations(List<VariationInput> variations) {
        if (variations == null) {
            return;
        }
        requireBatchLimit(variations.size(), "product.variantSync.overrides[].variations");
        for (VariationInput variation : variations) {
            if (variation == null) {
                throw new IllegalArgumentException("variation must not be null");
            }
            requireNonBlank(variation.typeId(), "variation.typeId");
            requireNonBlank(variation.optionId(), "variation.optionId");
        }
    }

    private static void validateVariantTypes(List<UpdateSellableProductInput.VariantTypeInput> variantTypes) {
        if (variantTypes == null) {
            return;
        }
        requireBatchLimit(variantTypes.size(), "product.variantSync.variantTypes");
        for (UpdateSellableProductInput.VariantTypeInput variantType : variantTypes) {
            if (variantType == null) {
                throw new IllegalArgumentException("product.variantSync.variantTypes must not contain null entries");
            }
            requireNonBlank(variantType.typeId(), "product.variantSync.variantTypes[].typeId");
            List<UpdateSellableProductInput.VariantOptionInput> options = variantType.options();
            if (options != null) {
                requireBatchLimit(options.size(), "product.variantSync.variantTypes[].options");
                for (UpdateSellableProductInput.VariantOptionInput option : options) {
                    if (option == null) {
                        throw new IllegalArgumentException(
                                "product.variantSync.variantTypes[].options must not contain null entries"
                        );
                    }
                    requireNonBlank(option.optionId(), "product.variantSync.variantTypes[].options[].optionId");
                }
            }
        }
    }

    private static void validatePricingLines(List<UpdateSellableProductInput.PricingLineInput> lines) {
        if (lines == null) {
            return;
        }
        requireBatchLimit(lines.size(), "pricingLines");
        for (UpdateSellableProductInput.PricingLineInput line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("pricingLines must not contain null entries");
            }
            requireNonBlank(line.sku(), "pricingLines[].sku");
            requireNonBlank(line.currencyCode(), "pricingLines[].currencyCode");
            SellableProductInputRules.validatePositivePrice(line.amount(), "pricingLines[].amount");
            validateQuantityRange(line.minQuantity(), line.maxQuantity(), "pricingLines[]");
            validatePriceRules(line.rules(), "pricingLines[].rules");
        }
    }

    private static void validateQuantityRange(Integer minQuantity, Integer maxQuantity, String prefix) {
        if (minQuantity != null && minQuantity < 1) {
            throw new IllegalArgumentException(prefix + ".minQuantity must be at least 1");
        }
        if (maxQuantity != null && maxQuantity < 1) {
            throw new IllegalArgumentException(prefix + ".maxQuantity must be at least 1");
        }
        if (minQuantity != null && maxQuantity != null && minQuantity > maxQuantity) {
            throw new IllegalArgumentException(prefix + ".minQuantity must not exceed maxQuantity");
        }
    }

    private static void validatePriceRules(List<PriceRuleInput> rules, String prefix) {
        if (rules == null) {
            return;
        }
        requireBatchLimit(rules.size(), prefix);
        for (PriceRuleInput rule : rules) {
            if (rule == null) {
                throw new IllegalArgumentException(prefix + " must not contain null entries");
            }
            requireNonBlank(rule.attribute(), prefix + "[].attribute");
            requireNonBlank(rule.value(), prefix + "[].value");
        }
    }

    private static void validateInventoryLines(List<InventorySyncLineInput> lines) {
        if (lines == null) {
            return;
        }
        requireBatchLimit(lines.size(), "inventoryLines");
        Set<String> seenCreatePairs = new HashSet<>();
        Set<String> seenAdjustItemIds = new HashSet<>();
        Set<String> seenUpsertPairs = new HashSet<>();
        for (InventorySyncLineInput line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("inventoryLines must not contain null entries");
            }
            String sku = requireNonBlank(line.sku(), "inventoryLines[].sku");
            String op = requireNonBlank(line.op(), "inventoryLines[].op");
            if ("CREATE".equalsIgnoreCase(op)) {
                String locationId = requireNonBlank(line.locationId(), "inventoryLines[].locationId");
                String pairKey = sku + "::" + locationId;
                boolean added = seenCreatePairs.add(pairKey);
                if (!added) {
                    throw new IllegalArgumentException("Duplicate inventory CREATE line for SKU and location: " + pairKey);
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
                String pairKey = sku + "::" + locationId;
                boolean added = seenUpsertPairs.add(pairKey);
                if (!added) {
                    throw new IllegalArgumentException("Duplicate inventory UPSERT line for SKU and location: " + pairKey);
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

    private static void validatePublicationLines(List<PublicationLineInput> lines, String fieldName) {
        if (lines == null) {
            return;
        }
        requireBatchLimit(lines.size(), fieldName);
        Set<String> seenPairs = new HashSet<>();
        for (PublicationLineInput line : lines) {
            if (line == null) {
                throw new IllegalArgumentException(fieldName + " must not contain null entries");
            }
            String sku = requireNonBlank(line.sku(), fieldName + "[].sku");
            String salesChannelId = requireNonBlank(line.salesChannelId(), fieldName + "[].salesChannelId");
            String pairKey = sku + "::" + salesChannelId;
            boolean added = seenPairs.add(pairKey);
            if (!added) {
                throw new IllegalArgumentException("Duplicate publication line in " + fieldName + ": " + pairKey);
            }
        }
    }

    private static void validateMedias(List<MediaInput> medias) {
        if (medias == null) {
            return;
        }
        requireBatchLimit(medias.size(), "medias");
        for (MediaInput media : medias) {
            if (media == null) {
                throw new IllegalArgumentException("medias must not contain null entries");
            }
            requireNonBlank(media.storageKey(), "medias[].storageKey");
        }
    }

    private static void validateDescriptions(List<DescriptionInput> descriptions) {
        if (descriptions == null) {
            return;
        }
        requireBatchLimit(descriptions.size(), "descriptions");
        for (DescriptionInput description : descriptions) {
            if (description == null) {
                throw new IllegalArgumentException("descriptions must not contain null entries");
            }
            requireNonBlank(description.name(), "descriptions[].name");
            requireNonBlank(description.description(), "descriptions[].description");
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
