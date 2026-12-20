package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record FinalizeRemovedVariantsCommand(
        Id merchantId,
        Id productId,
        List<Id> variantIds
) implements Command<Void> {

    public FinalizeRemovedVariantsCommand {
        variantIds = variantIds == null ? List.of() : List.copyOf(variantIds);
    }
}
