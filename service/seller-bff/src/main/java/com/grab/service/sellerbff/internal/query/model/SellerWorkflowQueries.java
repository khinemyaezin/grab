package com.grab.service.sellerbff.internal.query.model;

import com.grab.framework.cqrs.query.Query;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;

import java.util.Optional;

public final class SellerWorkflowQueries {

    private SellerWorkflowQueries() {
    }

    public record GetCreateSellableProductWorkflowQuery(
            String merchantId,
            String workflowId
    ) implements Query<Optional<CreateSellableProductWorkflowResult>> {}
}
