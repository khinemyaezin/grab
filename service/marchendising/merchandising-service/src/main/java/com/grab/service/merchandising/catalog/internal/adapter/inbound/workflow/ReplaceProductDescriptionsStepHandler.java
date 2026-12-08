package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.ReplaceProductDescriptionsCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceDescriptionsStepRequest;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductDescriptionsWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class ReplaceProductDescriptionsStepHandler
        implements WorkflowStepHandler<ReplaceDescriptionsStepRequest, WorkflowUnit> {

    private static final Logger log = Loggers.getLogger(ReplaceProductDescriptionsStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final ReplaceProductDescriptionsWorkflowMapper mapper;

    public ReplaceProductDescriptionsStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            ReplaceProductDescriptionsWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<ReplaceDescriptionsStepRequest, WorkflowUnit, ?> descriptor() {
        return CreateSellableProductStepDescriptors.REPLACE_DESCRIPTIONS;
    }

    @Override
    public WorkflowUnit invoke(ReplaceDescriptionsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog replace-descriptions workflow step executionId={} productId={}", executionId, productId);
        ReplaceProductDescriptionsCommand command = mapper.toCommand(request);
        commandBus.dispatch(command);
        return WorkflowUnit.INSTANCE;
    }
}
