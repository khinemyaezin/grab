package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record CreateProductSetCommand(
        Id merchantId,
        Product product,
        List<VariantType> variantTypes
) implements Command<CreateProductSetResult> {

    public record VariantType(
            String typeId,
            List<VariantOption> options
    ) {
    }

    public record VariantOption(
            String optionId
    ) {
    }

    public record Product(
            String name,
            Id categoryId,
            String condition,
            String conditionNote,
            String slug,
            String status,
            List<Variant> variants
    ) {
    }

    public record Description(
            String name,
            String title,
            String description
    ) {
    }

    public record Media(
            String type,
            String path
    ) {
    }

    public record Variant(
            String sku,
            String barcode,
            List<Variation> variations,
            Boolean manageInventory
    ) {
    }

    public record Variation(
            Id optionId,
            Id typeId
    ) {
    }
}
