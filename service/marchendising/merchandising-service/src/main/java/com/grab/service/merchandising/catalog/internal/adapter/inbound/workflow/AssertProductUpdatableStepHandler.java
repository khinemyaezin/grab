package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductUpdatableWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class AssertProductUpdatableStepHandler
        implements WorkflowStepHandler<AssertProductUpdatableStepRequest, AssertProductUpdatableStepResult> {

    private static final Logger log = Loggers.getLogger(AssertProductUpdatableStepHandler.class);
    private static final String MODULE = "catalog";

    private final QueryBus queryBus;
    private final AssertProductUpdatableWorkflowMapper mapper;

    public AssertProductUpdatableStepHandler(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            AssertProductUpdatableWorkflowMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<AssertProductUpdatableStepRequest, AssertProductUpdatableStepResult, ?> descriptor() {
        return UpdateSellableProductStepDescriptors.ASSERT_PRODUCT_UPDATABLE;
    }

    @Override
    public AssertProductUpdatableStepResult invoke(AssertProductUpdatableStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info(
                "Dispatching catalog assert-product-updatable workflow step executionId={} productId={}",
                executionId,
                productId
        );
        AssertProductUpdatableQuery query = mapper.toQuery(request);
        AssertProductUpdatableResult result = queryBus.dispatch(query);
        return mapper.toResponse(result);
    }
}
