package com.catalog.domain.exception;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;

public sealed interface CatalogDomainError extends MessageSource permits
        CatalogDomainError.InvalidProductStatusTransition,
        CatalogDomainError.ProductActivationRequiresActiveVariants,
        CatalogDomainError.CannotDeleteLastActiveVariant,
        CatalogDomainError.TooManyVariantCombinations,
        CatalogDomainError.ListingIncomplete,
        CatalogDomainError.ListingConditionRequired,
        CatalogDomainError.InvalidVariantTypeName,
        CatalogDomainError.InvalidVariantOptionName,
        CatalogDomainError.DuplicateVariantOption,
        CatalogDomainError.VariantOptionTypeMismatch,
        CatalogDomainError.DuplicateCategoryVariantTypeLink,
        CatalogDomainError.DuplicateSKU,
        CatalogDomainError.DuplicateVariantCombination,
        CatalogDomainError.CategoryNotLeaf,
        CatalogDomainError.InvalidSku,
        CatalogDomainError.InvalidProductTitle,
        CatalogDomainError.InvalidProductSlug,
        CatalogDomainError.InvalidRestoreTargetStatus,
        CatalogDomainError.InvalidProductStatusFilter,
        CatalogDomainError.ConcurrentModification,
        CatalogDomainError.DuplicateProductMedia,
        CatalogDomainError.VariantMediaNotOwnedByProduct,
        CatalogDomainError.VariantNotFound,
        CatalogDomainError.ProductNotPublishable,
        CatalogDomainError.ConditionNoteRequired,
        CatalogDomainError.InvalidConditionNote,
        CatalogDomainError.InvalidBarcode,
        CatalogDomainError.CategoryListingRestricted,
        CatalogDomainError.CategoryListingProhibited {

    record InvalidProductStatusTransition(String currentStatus, String newStatus) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_product_status_transition";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "currentStatus", currentStatus,
                    "newStatus", newStatus
            );
        }
    }

    record ProductActivationRequiresActiveVariants() implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.product_activation_requires_active_variants";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record CannotDeleteLastActiveVariant(String variantId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.cannot_delete_last_active_variant";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("variantId", variantId);
        }
    }

    record TooManyVariantCombinations(int totalCombinations, int maxAllowed) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.too_many_variant_combinations";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "totalCombinations", totalCombinations,
                    "maxAllowed", maxAllowed
            );
        }
    }

    record ListingIncomplete() implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.listing_incomplete";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record ListingConditionRequired() implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.listing_condition_required";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record InvalidVariantTypeName(String typeId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_variant_type_name";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("typeId", typeId);
        }
    }

    record InvalidVariantOptionName(String typeId, String optionId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_variant_option_name";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "typeId", typeId,
                    "optionId", optionId
            );
        }
    }

    record DuplicateVariantOption(String optionName, String typeName) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.duplicate_variant_option_id";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "optionName", optionName,
                    "typeName", typeName
            );
        }
    }

    record VariantOptionTypeMismatch(String typeId, String optionId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.variant_option_type_mismatch";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "typeId", typeId,
                    "optionId", optionId
            );
        }
    }

    record DuplicateCategoryVariantTypeLink(String categoryId, String typeId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.duplicate_category_variant_type_link";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "categoryId", categoryId,
                    "typeId", typeId
            );
        }
    }


    record DuplicateProductMedia(String identifier) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.duplicate_product_media";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("identifier", identifier);
        }
    }


    record DuplicateSKU(String sku) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.duplicate_sku";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "sku", sku
            );
        }
    }

    record VariantMediaNotOwnedByProduct(String variantId, String mediaId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.variant_media_not_owned_by_product";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "variantId", variantId,
                    "mediaId", mediaId
            );
        }
    }

    record VariantNotFound(String variantId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "cat.domain.variant_not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("variantId", variantId);
        }
    }

    record ProductNotPublishable(String currentStatus) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.product_not_publishable";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("currentStatus", currentStatus);
        }
    }

    record DuplicateVariantCombination() implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.CONFLICT;
        }

        @Override
        public String code() {
            return "cat.domain.duplicate_variant_combination";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record CategoryNotLeaf(String categoryId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.category_not_leaf";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("categoryId", categoryId);
        }
    }

    record InvalidSku(String sku) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_sku";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("sku", sku);
        }
    }

    record InvalidProductTitle() implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_product_title";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record InvalidProductSlug(String slug) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_product_slug";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("slug", slug);
        }
    }

    record InvalidRestoreTargetStatus(String targetStatus) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_restore_target_status";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("targetStatus", targetStatus);
        }
    }

    record InvalidProductStatusFilter(String status) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.invalid_product_status_filter";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("status", status);
        }
    }

    record ConcurrentModification(String resourceType, String resourceId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.CONFLICT;
        }

        @Override
        public String code() {
            return "cat.domain.concurrent_modification";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "resourceType", resourceType,
                    "resourceId", resourceId
            );
        }
    }

    record ConditionNoteRequired(String condition) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.product.condition_note_required";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("condition", condition);
        }
    }

    record InvalidConditionNote(int maxLength) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.product.invalid_condition_note";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("maxLength", maxLength);
        }
    }

    record InvalidBarcode(String barcode) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "cat.domain.variant.invalid_barcode";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("barcode", barcode);
        }
    }

    record CategoryListingRestricted(String categoryId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.category.listing_restricted";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("categoryId", categoryId);
        }
    }

    record CategoryListingProhibited(String categoryId) implements CatalogDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BUSINESS_RULE;
        }

        @Override
        public String code() {
            return "cat.domain.category.listing_prohibited";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("categoryId", categoryId);
        }
    }
}
