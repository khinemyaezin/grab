package com.pricing.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record DeletePriceSetsBatchCommand(
        List<Id> priceSetIds
) implements Command<Void> {
}
