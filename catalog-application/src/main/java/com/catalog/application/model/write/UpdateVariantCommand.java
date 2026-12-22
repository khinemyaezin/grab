package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record UpdateVariantCommand(
        Id merchantId,
        Id productId,
        Id variantId,
        String sku,
        String barcode,
        Boolean manageInventory,
        Long expectedProductVersion,
        Long expectedVariantVersion
) implements Command<UpdateVariantResult> {
}
