package com.grab.service.sellerbff.port.outbound;

import com.grab.framework.id.Id;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SellerProductCatalogOutboundPort {

    ProductOutboundResult createProduct(CreateProductRecord record);

    ProductOutboundResult updateProduct(Id merchantId, Id productId, UpdateProductRecord record);

    void deleteProduct(Id merchantId, Id productId);

    ProductOutboundResult updateProductStatus(Id merchantId, Id productId, String status);

    Optional<ProductOutboundResult> findProductById(Id merchantId, Id productId);

    Optional<ProductOutboundResult> findProductBySlug(Id merchantId, String slug);

    ProductSummaryPageOutboundResult searchProducts(ProductSearchCriteriaRecord criteria);

    Optional<VariantOutboundResult> findVariantById(Id merchantId, Id productId, Id variantId);

    List<VariantTypeOutboundResult> listVariantTypes(String name);

    List<VariantOptionOutboundResult> listVariantOptions(String name, String typeId);

    ProductMediaUploadOutboundResult createStagedMediaUpload(CreateStagedMediaUploadRecord record);

    ProductMediaUploadOutboundResult createProductMediaUpload(CreateProductMediaUploadRecord record);

    ProductMediaOutboundResult replaceProductMedia(ReplaceProductMediaRecord record);

    ProductDescriptionsOutboundResult replaceProductDescriptions(ReplaceProductDescriptionsRecord record);

    SetVariantMediaOutboundResult setVariantMedia(SetVariantMediaRecord record);

    ProductModerationOutboundResult moderateProduct(ModerateProductRecord record);

    void deleteVariant(Id merchantId, Id productId, Id variantId);

    void restoreVariant(Id merchantId, Id productId, Id variantId);

    VariationMatrixOutboundResult generateVariationMatrix(VariationMatrixRequestRecord request);

    record CreateProductRecord(
            Id merchantId,
            String name,
            Id categoryId,
            String condition,
            String conditionNote,
            String slug,
            String status,
            List<CreateVariantRecord> variants
    ) {}

    record CreateVariantRecord(
            String sku,
            String barcode,
            boolean manageInventory
    ) {}

    record UpdateProductRecord(
            String name,
            Id categoryId,
            String condition,
            String conditionNote,
            String slug,
            Long expectedProductVersion
    ) {}

    record ProductSearchCriteriaRecord(
            Id merchantId,
            String query,
            String variantStatus,
            Id categoryId,
            String productStatus,
            int page,
            int size
    ) {}

    record CreateStagedMediaUploadRecord(
            Id merchantId,
            String filename,
            String contentType,
            Long sizeBytes
    ) {}

    record CreateProductMediaUploadRecord(
            Id merchantId,
            Id productId,
            String filename,
            String contentType,
            Long sizeBytes
    ) {}

    record ReplaceProductMediaRecord(
            Id merchantId,
            Id productId,
            List<ReplaceMediaItemRecord> medias
    ) {}

    record ReplaceMediaItemRecord(
            String id,
            String storageKey,
            String contentType,
            Integer rank
    ) {}

    record ProductMediaOutboundResult(
            String productId,
            List<MediaOutboundResult> medias
    ) {}

    record ReplaceProductDescriptionsRecord(
            Id merchantId,
            Id productId,
            List<DescriptionOutboundResult> descriptions
    ) {}

    record ProductDescriptionsOutboundResult(
            String productId,
            List<DescriptionOutboundResult> descriptions
    ) {}

    record SetVariantMediaRecord(
            Id merchantId,
            Id productId,
            Id variantId,
            List<String> mediaIds,
            String thumbnailMediaId
    ) {}

    record SetVariantMediaOutboundResult(
            String productId,
            String variantId,
            List<String> mediaIds,
            String thumbnailMediaId
    ) {}

    record ModerateProductRecord(
            Id merchantId,
            Id productId,
            String action,
            String reason,
            String targetStatus
    ) {}

    record ProductModerationOutboundResult(
            String productId,
            String action,
            String oldStatus,
            String newStatus,
            String reason
    ) {}

    record ProductMediaUploadOutboundResult(
            String url,
            String method,
            Map<String, String> requiredHeaders,
            String storageKey,
            Instant expiresAt
    ) {}

    record VariationMatrixRequestRecord(
            List<VariationMatrixVariantRecord> variants,
            List<VariationMatrixVariantTypeRecord> variantTypes
    ) {}

    record VariationMatrixVariantTypeRecord(
            String typeId,
            List<VariationMatrixVariantOptionRecord> options
    ) {}

    record VariationMatrixVariantOptionRecord(
            String optionId
    ) {}

    record VariationMatrixVariantRecord(
            String matrixKey,
            List<VariationMatrixVariationRecord> variations
    ) {}

    record VariationMatrixVariationRecord(
            String optionId,
            String typeId
    ) {}

    record VariationMatrixOutboundResult(
            List<VariationMatrixResultVariant> variants,
            List<String> collapsedSku,
            List<VariationMatrixVariantTypeRecord> variantTypes
    ) {}

    record VariationMatrixResultVariant(
            String matrixKey,
            String originalMatrixKey,
            List<VariationMatrixVariationRecord> variations
    ) {}

    record ProductOutboundResult(
            String id,
            String name,
            String categoryId,
            String categoryName,
            CategoryOutboundResult category,
            String condition,
            String conditionNote,
            String status,
            String slug,
            long version,
            List<DescriptionOutboundResult> descriptions,
            List<MediaOutboundResult> medias,
            List<VariantOutboundResult> variants,
            List<ProductVariantTypeOutboundResult> variantTypes
    ) {}

    record CategoryOutboundResult(
            String id,
            String name
    ) {}

    record DescriptionOutboundResult(
            String id,
            String name,
            String title,
            String description
    ) {}

    record MediaOutboundResult(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {}

    record ProductVariantTypeOutboundResult(
            String typeId,
            String typeName,
            List<ProductVariantOptionOutboundResult> options
    ) {}

    record ProductVariantOptionOutboundResult(
            String optionId,
            String optionName
    ) {}

    record VariantOutboundResult(
            String id,
            String variantId,
            String productId,
            String productName,
            long productVersion,
            String sku,
            String barcode,
            String status,
            String matrixKey,
            boolean manageInventory,
            long version,
            List<VariantVariationOutboundResult> variations,
            List<String> mediaIds,
            String thumbnailMediaId,
            List<VariantPublicationOutboundResult> publications
    ) {}

    record VariantVariationOutboundResult(
            String optionId,
            String optionName,
            String typeId,
            String typeName
    ) {}

    record VariantPublicationOutboundResult(
            String salesChannelId
    ) {}

    record ProductSummaryOutboundResult(
            String productId,
            String productName,
            String status,
            String slug,
            String categoryName,
            String categoryId,
            String condition,
            String conditionNote,
            MediaOutboundResult thumbnail,
            List<VariantPublicationOutboundResult> publications
    ) {}

    record ProductSummaryPageOutboundResult(
            List<ProductSummaryOutboundResult> content,
            int page,
            int size,
            long totalElements
    ) {}

    record VariantTypeOutboundResult(
            String id,
            String name
    ) {}

    record VariantOptionOutboundResult(
            String id,
            String name,
            String typeId,
            String typeName
    ) {}
}
