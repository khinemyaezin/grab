package com.grab.service.sellerbff.internal.command.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartCreateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.StartWorkflowOutboundRequest;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.StartWorkflowOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class StartCreateSellableProductWorkflowCommandHandler
        implements CommandHandler<StartCreateSellableProductWorkflowCommand, CreateSellableProductWorkflowResult> {

    private final SellerWorkflowOutboundPort workflowOutboundPort;
    private final ObjectMapper objectMapper;

    public StartCreateSellableProductWorkflowCommandHandler(
            SellerWorkflowOutboundPort workflowOutboundPort,
            ObjectMapper objectMapper
    ) {
        this.workflowOutboundPort = workflowOutboundPort;
        this.objectMapper = objectMapper;
    }

    @Override
    public CreateSellableProductWorkflowResult handle(StartCreateSellableProductWorkflowCommand command) {
        String idempotencyKey = resolveIdempotencyKey(command.idempotencyKey());
        String inputJson = serializeInput(command.input());
        StartWorkflowOutboundRequest outboundRequest = new StartWorkflowOutboundRequest(
                CreateSellableProductStepDescriptors.WORKFLOW_NAME,
                CreateSellableProductStepDescriptors.WORKFLOW_VERSION,
                CreateSellableProductStepDescriptors.PAYLOAD_VERSION,
                command.merchantId(),
                inputJson,
                idempotencyKey
        );
        StartWorkflowOutboundResult started = workflowOutboundPort.startWorkflow(outboundRequest);
        return new CreateSellableProductWorkflowResult(
                started.executionId(),
                started.status(),
                null,
                null,
                List.of(),
                List.of(),
                null
        );
    }

    @Override
    public Class<StartCreateSellableProductWorkflowCommand> getCommandType() {
        return StartCreateSellableProductWorkflowCommand.class;
    }

    private String resolveIdempotencyKey(String requestedKey) {
        if (requestedKey != null && !requestedKey.isBlank()) {
            return requestedKey;
        }
        UUID generated = UUID.randomUUID();
        return generated.toString();
    }

    private String serializeInput(Object input) {
        try {
            return objectMapper.writeValueAsString(input);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize create-sellable-product workflow input", exception);
        }
    }
}
