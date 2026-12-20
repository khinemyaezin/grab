package com.catalog.application.service;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.catalog.application.model.write.PublishProductToChannelCommand;
import com.catalog.application.model.write.PublishProductToChannelResult;
import com.catalog.application.port.inbound.PublishProductTargetsUseCase;
import com.catalog.application.port.inbound.PublishProductToChannelUseCase;
import com.grab.framework.id.Id;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PublishProductTargetsService implements PublishProductTargetsUseCase {

    private final PublishProductToChannelUseCase publishProductToChannelUseCase;

    public PublishProductTargetsService(PublishProductToChannelUseCase publishProductToChannelUseCase) {
        this.publishProductToChannelUseCase = Objects.requireNonNull(
                publishProductToChannelUseCase,
                "publishProductToChannelUseCase"
        );
    }

    @Override
    public PublishProductTargetsResult execute(PublishProductTargetsCommand command) {
        Id merchantId = command.merchantId();
        Id productId = command.productId();
        List<PublishProductTargetsCommand.Target> targets = command.targets();
        List<PublishProductTargetsResult.PublishedTarget> published = new ArrayList<>();
        List<PublishProductTargetsResult.PublishedTarget> newlyPublished = new ArrayList<>();
        if (targets != null) {
            for (PublishProductTargetsCommand.Target target : targets) {
                Id variantId = target.variantId();
                Id salesChannelId = target.salesChannelId();
                PublishProductToChannelCommand singleCommand = new PublishProductToChannelCommand(
                        merchantId,
                        productId,
                        variantId,
                        salesChannelId,
                        command.bypassStatusCheck()
                );
                PublishProductToChannelResult singleResult = publishProductToChannelUseCase.execute(singleCommand);
                String variantValue = variantId.getValue();
                String channelValue = salesChannelId.getValue();
                PublishProductTargetsResult.PublishedTarget publishedTarget =
                        new PublishProductTargetsResult.PublishedTarget(variantValue, channelValue);
                published.add(publishedTarget);
                if (singleResult != null && singleResult.written()) {
                    newlyPublished.add(publishedTarget);
                }
            }
        }
        List<PublishProductTargetsResult.PublishedTarget> immutableTargets = List.copyOf(published);
        List<PublishProductTargetsResult.PublishedTarget> immutableNewTargets = List.copyOf(newlyPublished);
        return new PublishProductTargetsResult(immutableTargets, immutableNewTargets);
    }
}
