package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertVariantUpdatableWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class AssertVariantUpdatableStepHandler
        implements WorkflowStepHandler<AssertVariantUpdatableStepRequest, AssertVariantUpdatableStepResult> {

    private static final Logger log = Loggers.getLogger(AssertVariantUpdatableStepHandler.class);
    private static final String MODULE = "catalog";

    private final QueryBus queryBus;
    private final AssertVariantUpdatableWorkflowMapper mapper;

    public AssertVariantUpdatableStepHandler(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            AssertVariantUpdatableWorkflowMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<AssertVariantUpdatableStepRequest, AssertVariantUpdatableStepResult, ?> descriptor() {
        return UpdateProductVariantStepDescriptors.ASSERT_VARIANT_UPDATABLE;
    }

    @Override
    public AssertVariantUpdatableStepResult invoke(AssertVariantUpdatableStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String variantId = request.variantId();
        log.info(
                "Dispatching catalog assert-variant-updatable workflow step executionId={} variantId={}",
                executionId,
                variantId
        );
        AssertVariantUpdatableQuery query = mapper.toQuery(request);
        AssertVariantUpdatableResult result = queryBus.dispatch(query);
        return mapper.toResponse(result);
    }
}
