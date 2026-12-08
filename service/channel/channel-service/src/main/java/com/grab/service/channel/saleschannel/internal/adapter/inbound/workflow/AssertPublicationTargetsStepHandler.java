package com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.channel.internal.error.ChannelWorkflowException;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow.mapper.AssertPublicationTargetsWorkflowMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class AssertPublicationTargetsStepHandler
        implements WorkflowStepHandler<AssertPublicationTargetsStepRequest, WorkflowUnit> {

    private static final Logger log = Loggers.getLogger(AssertPublicationTargetsStepHandler.class);
    private static final String MODULE = "saleschannel";

    private final QueryBus queryBus;
    private final AssertPublicationTargetsWorkflowMapper mapper;

    public AssertPublicationTargetsStepHandler(
            @Qualifier("channelQueryBus") QueryBus queryBus,
            AssertPublicationTargetsWorkflowMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<AssertPublicationTargetsStepRequest, WorkflowUnit, ?> descriptor() {
        return SharedSellableProductStepDescriptors.ASSERT_PUBLICATION_TARGETS;
    }

    @Override
    public WorkflowUnit invoke(AssertPublicationTargetsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        ChannelWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info(
                "Dispatching saleschannel assert-publication-targets workflow step executionId={} merchantId={}",
                executionId,
                merchantId
        );
        AssertPublicationTargetsQuery query = mapper.toQuery(request);
        queryBus.dispatch(query);
        return WorkflowUnit.INSTANCE;
    }
}
