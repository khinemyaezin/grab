package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductPublishableWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class AssertProductPublishableStepHandler
        implements WorkflowStepHandler<AssertProductPublishableStepRequest, WorkflowUnit> {

    private static final Logger log = Loggers.getLogger(AssertProductPublishableStepHandler.class);
    private static final String MODULE = "catalog";

    private final QueryBus queryBus;
    private final AssertProductPublishableWorkflowMapper mapper;

    public AssertProductPublishableStepHandler(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            AssertProductPublishableWorkflowMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<AssertProductPublishableStepRequest, WorkflowUnit, ?> descriptor() {
        return SharedSellableProductStepDescriptors.ASSERT_PRODUCT_PUBLISHABLE;
    }

    @Override
    public WorkflowUnit invoke(AssertProductPublishableStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog assert-product-publishable workflow step executionId={} productId={}", executionId, productId);
        AssertProductPublishableQuery query = mapper.toQuery(request);
        queryBus.dispatch(query);
        return WorkflowUnit.INSTANCE;
    }
}
