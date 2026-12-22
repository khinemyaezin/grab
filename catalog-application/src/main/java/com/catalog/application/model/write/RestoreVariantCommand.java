package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record RestoreVariantCommand(
        Id merchantId,
        Id productId,
        Id variantId,
        String expectedCurrentSku,
        String previousSku,
        String previousBarcode,
        boolean previousManageInventory
) implements Command<Void> {
}
