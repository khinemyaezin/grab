package com.catalog.application.service;

import com.catalog.application.model.write.UnpublishProductFromChannelCommand;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.port.inbound.UnpublishProductFromChannelUseCase;
import com.catalog.application.port.inbound.UnpublishProductTargetsUseCase;
import com.grab.framework.id.Id;

import java.util.List;
import java.util.Objects;

public class UnpublishProductTargetsService implements UnpublishProductTargetsUseCase {

    private final UnpublishProductFromChannelUseCase unpublishProductFromChannelUseCase;

    public UnpublishProductTargetsService(UnpublishProductFromChannelUseCase unpublishProductFromChannelUseCase) {
        this.unpublishProductFromChannelUseCase = Objects.requireNonNull(
                unpublishProductFromChannelUseCase,
                "unpublishProductFromChannelUseCase"
        );
    }

    @Override
    public void execute(UnpublishProductTargetsCommand command) {
        Id merchantId = command.merchantId();
        Id productId = command.productId();
        List<UnpublishProductTargetsCommand.Target> targets = command.targets();
        if (targets == null) {
            return;
        }
        for (UnpublishProductTargetsCommand.Target target : targets) {
            Id variantId = target.variantId();
            Id salesChannelId = target.salesChannelId();
            UnpublishProductFromChannelCommand singleCommand = new UnpublishProductFromChannelCommand(
                    merchantId,
                    productId,
                    variantId,
                    salesChannelId
            );
            unpublishProductFromChannelUseCase.execute(singleCommand);
        }
    }
}
