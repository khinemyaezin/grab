package com.catalog.application.service;

import com.catalog.application.model.write.UnpublishProductFromChannelCommand;
import com.catalog.application.model.write.UnpublishProductFromChannelResult;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.catalog.application.port.inbound.UnpublishProductFromChannelUseCase;
import com.catalog.application.port.inbound.UnpublishProductTargetsUseCase;
import com.grab.framework.id.Id;

import java.util.ArrayList;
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
    public UnpublishProductTargetsResult execute(UnpublishProductTargetsCommand command) {
        Id merchantId = command.merchantId();
        Id productId = command.productId();
        List<UnpublishProductTargetsCommand.Target> targets = command.targets();
        List<UnpublishProductTargetsResult.UnpublishedTarget> unpublished = new ArrayList<>();
        if (targets != null) {
            for (UnpublishProductTargetsCommand.Target target : targets) {
                Id variantId = target.variantId();
                Id salesChannelId = target.salesChannelId();
                UnpublishProductFromChannelCommand singleCommand = new UnpublishProductFromChannelCommand(
                        merchantId,
                        productId,
                        variantId,
                        salesChannelId
                );
                UnpublishProductFromChannelResult result = unpublishProductFromChannelUseCase.execute(singleCommand);
                if (result != null && result.deleted()) {
                    String variantValue = variantId.getValue();
                    String channelValue = salesChannelId.getValue();
                    UnpublishProductTargetsResult.UnpublishedTarget unpublishedTarget =
                            new UnpublishProductTargetsResult.UnpublishedTarget(variantValue, channelValue);
                    unpublished.add(unpublishedTarget);
                }
            }
        }
        List<UnpublishProductTargetsResult.UnpublishedTarget> immutableTargets = List.copyOf(unpublished);
        return new UnpublishProductTargetsResult(immutableTargets);
    }
}
