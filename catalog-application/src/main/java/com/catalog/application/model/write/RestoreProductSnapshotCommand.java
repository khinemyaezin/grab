package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record RestoreProductSnapshotCommand(
        Id merchantId,
        Id productId,
        String expectedCurrentName,
        Id expectedCurrentCategoryId,
        String expectedCurrentSlug,
        ProductBeforeSnapshot snapshot
) implements Command<Void> {}
