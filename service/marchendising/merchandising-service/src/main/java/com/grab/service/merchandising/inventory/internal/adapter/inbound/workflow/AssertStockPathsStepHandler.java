package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AssertStockPathsWorkflowMapper;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class AssertStockPathsStepHandler
        implements WorkflowStepHandler<AssertStockPathsStepRequest, WorkflowUnit> {

    private static final Logger log = Loggers.getLogger(AssertStockPathsStepHandler.class);
    private static final String MODULE = "inventory";

    private final QueryBus queryBus;
    private final AssertStockPathsWorkflowMapper mapper;

    public AssertStockPathsStepHandler(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            AssertStockPathsWorkflowMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<AssertStockPathsStepRequest, WorkflowUnit, ?> descriptor() {
        return SharedSellableProductStepDescriptors.ASSERT_STOCK_PATHS;
    }

    @Override
    public WorkflowUnit invoke(AssertStockPathsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Dispatching inventory assert-stock-paths workflow step executionId={}", executionId);
        AssertChannelStockPathsQuery query = mapper.toQuery(request);
        queryBus.dispatch(query);
        return WorkflowUnit.INSTANCE;
    }
}
