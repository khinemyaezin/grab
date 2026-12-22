package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateVariantRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.DescriptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductDescriptionsOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaUploadOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductModerationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ReplaceMediaItemRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaOutboundResult;

import java.util.List;

public final class SellerProductCommands {

    private SellerProductCommands() {}

    public record CreateSellerProductCommand(
            Id merchantId,
            String name,
            Id categoryId,
            String condition,
            String conditionNote,
            String slug,
            String status,
            List<CreateVariantRecord> variants
    ) implements Command<ProductOutboundResult> {}

    public record UpdateSellerProductCommand(
            Id merchantId,
            Id productId,
            String name,
            Id categoryId,
            String condition,
            String conditionNote,
            String slug,
            Long expectedProductVersion
    ) implements Command<ProductOutboundResult> {}

    public record DeleteSellerProductCommand(
            Id merchantId,
            Id productId
    ) implements Command<Void> {}

    public record UpdateSellerProductStatusCommand(
            Id merchantId,
            Id productId,
            String status
    ) implements Command<ProductOutboundResult> {}

    public record CreateStagedMediaUploadCommand(
            Id merchantId,
            String filename,
            String contentType,
            Long sizeBytes
    ) implements Command<ProductMediaUploadOutboundResult> {}

    public record CreateProductMediaUploadCommand(
            Id merchantId,
            Id productId,
            String filename,
            String contentType,
            Long sizeBytes
    ) implements Command<ProductMediaUploadOutboundResult> {}

    public record ReplaceProductMediaCommand(
            Id merchantId,
            Id productId,
            List<ReplaceMediaItemRecord> medias
    ) implements Command<ProductMediaOutboundResult> {}

    public record ReplaceProductDescriptionsCommand(
            Id merchantId,
            Id productId,
            List<DescriptionOutboundResult> descriptions
    ) implements Command<ProductDescriptionsOutboundResult> {}

    public record SetVariantMediaCommand(
            Id merchantId,
            Id productId,
            Id variantId,
            List<String> mediaIds,
            String thumbnailMediaId
    ) implements Command<SetVariantMediaOutboundResult> {}

    public record ModerateSellerProductCommand(
            Id merchantId,
            Id productId,
            String action,
            String reason,
            String targetStatus
    ) implements Command<ProductModerationOutboundResult> {}

    public record DeleteSellerVariantCommand(
            Id merchantId,
            Id productId,
            Id variantId
    ) implements Command<Void> {}

    public record RestoreSellerVariantCommand(
            Id merchantId,
            Id productId,
            Id variantId
    ) implements Command<Void> {}
}
