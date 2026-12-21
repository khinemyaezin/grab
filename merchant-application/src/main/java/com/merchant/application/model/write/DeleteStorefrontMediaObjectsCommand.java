package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.util.List;

public record DeleteStorefrontMediaObjectsCommand(List<String> storageKeys) implements Command<Void> {
    public DeleteStorefrontMediaObjectsCommand {
        storageKeys = storageKeys == null ? List.of() : List.copyOf(storageKeys);
    }
}
