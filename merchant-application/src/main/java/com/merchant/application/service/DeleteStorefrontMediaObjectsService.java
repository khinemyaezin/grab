package com.merchant.application.service;

import com.merchant.application.model.write.DeleteStorefrontMediaObjectsCommand;
import com.merchant.application.port.inbound.DeleteStorefrontMediaObjectsUseCase;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteStorefrontMediaObjectsService implements DeleteStorefrontMediaObjectsUseCase {

    private final StorefrontMediaStoragePort mediaStorage;

    @Override
    public void execute(DeleteStorefrontMediaObjectsCommand command) {
        if (command == null || command.storageKeys().isEmpty()) {
            return;
        }
        for (String rawKey : command.storageKeys()) {
            if (rawKey != null && !rawKey.isBlank()) {
                mediaStorage.delete(new StorefrontMediaKey(rawKey));
            }
        }
    }
}
