package com.grab.service.workflow.internal.definition.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.VariationInput;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class CreateSellableProductValidator {

    static final int MAX_BATCH_SIZE = 100;

    private CreateSellableProductValidator() {
    }

    static void validateStart(String callerScope, CreateSellableProductInput input) {
        if (input == null) {
            throw new IllegalArgumentException("input must not be null");
        }
        String merchantId = requireNonBlank(input.merchantId(), "merchantId");
        requireNonBlank(callerScope, "callerScope");
        if (!callerScope.equals(merchantId)) {
            throw new WorkflowAuthorizationException("Caller scope must match input merchantId");
        }
        requireNonBlank(input.actorId(), "actorId");

        CreateSellableProductInput.ProductInput product = input.product();
        if (product == null) {
            throw new IllegalArgumentException("product must not be null");
        }
        requireNonBlank(product.name(), "product.name");
        requireNonBlank(product.categoryId(), "product.categoryId");
        requireNonBlank(product.condition(), "product.condition");

        Map<String, Boolean> variantInventoryFlags = validateVariants(product.variants());
        validateVariantTypes(input.variantTypes());
        validatePricingLines(input.pricingLines(), variantInventoryFlags);
        validateInventoryLines(input.inventoryLines(), variantInventoryFlags);
        validatePublicationLines(input.publicationLines(), variantInventoryFlags);
        validateMedias(input.medias());
        validateDescriptions(input.descriptions());
    }

    private static Map<String, Boolean> validateVariants(List<CreateSellableProductInput.VariantInput> variants) {
        if (variants == null || variants.isEmpty()) {
            throw new IllegalArgumentException("product.variants must not be empty");
        }
        requireBatchLimit(variants.size(), "product.variants");
        Map<String, Boolean> variantInventoryFlags = new HashMap<>();
        for (CreateSellableProductInput.VariantInput variant : variants) {
            if (variant == null) {
                throw new IllegalArgumentException("product.variants must not contain null entries");
            }
            String sku = requireNonBlank(variant.sku(), "product.variants[].sku").trim();
            String normalizedSku = sku.toLowerCase(Locale.ROOT);
            Boolean manageInventory = variant.manageInventory();
            boolean tracked = !Boolean.FALSE.equals(manageInventory);
            Boolean previous = variantInventoryFlags.put(normalizedSku, tracked);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate variant SKU: " + sku);
            }
            validateVariations(variant.variations());
        }
        return variantInventoryFlags;
    }

    private static void validateVariations(List<VariationInput> variations) {
        if (variations == null) {
            return;
        }
        requireBatchLimit(variations.size(), "product.variants[].variations");
        for (VariationInput variation : variations) {
            if (variation == null) {
                throw new IllegalArgumentException("variation must not be null");
            }
            requireNonBlank(variation.typeId(), "variation.typeId");
            requireNonBlank(variation.optionId(), "variation.optionId");
        }
    }

    private static void validateVariantTypes(List<CreateSellableProductInput.VariantTypeInput> variantTypes) {
        if (variantTypes == null) {
            return;
        }
        requireBatchLimit(variantTypes.size(), "variantTypes");
        for (CreateSellableProductInput.VariantTypeInput variantType : variantTypes) {
            if (variantType == null) {
                throw new IllegalArgumentException("variantTypes must not contain null entries");
            }
            requireNonBlank(variantType.typeId(), "variantTypes[].typeId");
            List<CreateSellableProductInput.VariantOptionInput> options = variantType.options();
            if (options != null) {
                requireBatchLimit(options.size(), "variantTypes[].options");
                for (CreateSellableProductInput.VariantOptionInput option : options) {
                    if (option == null) {
                        throw new IllegalArgumentException("variantTypes[].options must not contain null entries");
                    }
                    requireNonBlank(option.optionId(), "variantTypes[].options[].optionId");
                }
            }
        }
    }

    private static void validatePricingLines(
            List<CreateSellableProductInput.PricingLineInput> pricingLines,
            Map<String, Boolean> variantInventoryFlags
    ) {
        if (pricingLines == null) {
            return;
        }
        requireBatchLimit(pricingLines.size(), "pricingLines");
        for (CreateSellableProductInput.PricingLineInput line : pricingLines) {
            if (line == null) {
                throw new IllegalArgumentException("pricingLines must not contain null entries");
            }
            String sku = requireNonBlank(line.sku(), "pricingLines[].sku").trim();
            if (!variantInventoryFlags.containsKey(sku.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Pricing line references unknown variant SKU: " + sku);
            }
            requireNonBlank(line.currencyCode(), "pricingLines[].currencyCode");
            BigDecimal amount = line.amount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("pricingLines[].amount must be non-negative");
            }
            Integer minQuantity = line.minQuantity();
            Integer maxQuantity = line.maxQuantity();
            if (minQuantity != null && minQuantity < 1) {
                throw new IllegalArgumentException("pricingLines[].minQuantity must be at least 1");
            }
            if (maxQuantity != null && maxQuantity < 1) {
                throw new IllegalArgumentException("pricingLines[].maxQuantity must be at least 1");
            }
            if (minQuantity != null && maxQuantity != null && minQuantity > maxQuantity) {
                throw new IllegalArgumentException("pricingLines[].minQuantity must not exceed maxQuantity");
            }
            validatePriceRules(line.rules());
        }
    }

    private static void validatePriceRules(List<PriceRuleInput> rules) {
        if (rules == null) {
            return;
        }
        requireBatchLimit(rules.size(), "pricingLines[].rules");
        for (PriceRuleInput rule : rules) {
            if (rule == null) {
                throw new IllegalArgumentException("pricingLines[].rules must not contain null entries");
            }
            requireNonBlank(rule.attribute(), "pricingLines[].rules[].attribute");
            requireNonBlank(rule.value(), "pricingLines[].rules[].value");
        }
    }

    private static void validateInventoryLines(
            List<CreateSellableProductInput.InventoryLineInput> inventoryLines,
            Map<String, Boolean> variantInventoryFlags
    ) {
        if (inventoryLines == null) {
            return;
        }
        requireBatchLimit(inventoryLines.size(), "inventoryLines");
        Set<String> seenPairs = new HashSet<>();
        for (CreateSellableProductInput.InventoryLineInput line : inventoryLines) {
            if (line == null) {
                throw new IllegalArgumentException("inventoryLines must not contain null entries");
            }
            String sku = requireNonBlank(line.sku(), "inventoryLines[].sku").trim();
            String normalizedSku = sku.toLowerCase(Locale.ROOT);
            Boolean tracked = variantInventoryFlags.get(normalizedSku);
            if (tracked == null) {
                throw new IllegalArgumentException("Inventory line references unknown variant SKU: " + sku);
            }
            if (!tracked) {
                throw new IllegalArgumentException("Inventory line targets unmanaged variant SKU: " + sku);
            }
            String locationId = requireNonBlank(line.locationId(), "inventoryLines[].locationId");
            String pairKey = normalizedSku + "::" + locationId;
            boolean added = seenPairs.add(pairKey);
            if (!added) {
                throw new IllegalArgumentException("Duplicate inventory line for SKU and location: " + pairKey);
            }
            if (line.initialQuantity() < 0) {
                throw new IllegalArgumentException("inventoryLines[].initialQuantity must be non-negative");
            }
            requireOptionalNonNegative(line.safetyStock(), "inventoryLines[].safetyStock");
            requireOptionalNonNegative(line.reorderPoint(), "inventoryLines[].reorderPoint");
            requireOptionalNonNegative(line.reorderQuantity(), "inventoryLines[].reorderQuantity");
            requireOptionalNonNegative(line.maxStock(), "inventoryLines[].maxStock");
        }
    }

    private static void validatePublicationLines(
            List<PublicationLineInput> publicationLines,
            Map<String, Boolean> variantInventoryFlags
    ) {
        if (publicationLines == null) {
            return;
        }
        requireBatchLimit(publicationLines.size(), "publicationLines");
        Set<String> seenPairs = new HashSet<>();
        for (PublicationLineInput line : publicationLines) {
            if (line == null) {
                throw new IllegalArgumentException("publicationLines must not contain null entries");
            }
            String sku = requireNonBlank(line.sku(), "publicationLines[].sku").trim();
            String normalizedSku = sku.toLowerCase(Locale.ROOT);
            if (!variantInventoryFlags.containsKey(normalizedSku)) {
                throw new IllegalArgumentException("Publication line references unknown variant SKU: " + sku);
            }
            String salesChannelId = requireNonBlank(line.salesChannelId(), "publicationLines[].salesChannelId");
            String pairKey = normalizedSku + "::" + salesChannelId;
            boolean added = seenPairs.add(pairKey);
            if (!added) {
                throw new IllegalArgumentException("Duplicate publication line for SKU and salesChannel: " + pairKey);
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
