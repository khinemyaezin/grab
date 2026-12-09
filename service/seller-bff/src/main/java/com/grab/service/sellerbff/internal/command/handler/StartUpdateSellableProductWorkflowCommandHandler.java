package com.grab.service.sellerbff.internal.command.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateSellableProductWorkflowResult;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.StartWorkflowOutboundRequest;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.StartWorkflowOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class StartUpdateSellableProductWorkflowCommandHandler
        implements CommandHandler<StartUpdateSellableProductWorkflowCommand, UpdateSellableProductWorkflowResult> {

    private final SellerWorkflowOutboundPort workflowOutboundPort;
    private final ObjectMapper objectMapper;

    public StartUpdateSellableProductWorkflowCommandHandler(
            SellerWorkflowOutboundPort workflowOutboundPort,
            ObjectMapper objectMapper
    ) {
        this.workflowOutboundPort = workflowOutboundPort;
        this.objectMapper = objectMapper;
    }

    @Override
    public UpdateSellableProductWorkflowResult handle(StartUpdateSellableProductWorkflowCommand command) {
        String idempotencyKey = resolveIdempotencyKey(command.idempotencyKey());
        String inputJson = serializeInput(command.input());
        StartWorkflowOutboundRequest outboundRequest = new StartWorkflowOutboundRequest(
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                UpdateSellableProductStepDescriptors.WORKFLOW_VERSION,
                UpdateSellableProductStepDescriptors.PAYLOAD_VERSION,
                command.merchantId(),
                inputJson,
                idempotencyKey
        );
        StartWorkflowOutboundResult started = workflowOutboundPort.startWorkflow(outboundRequest);
        String productId = command.input() != null ? command.input().productId() : null;
        return new UpdateSellableProductWorkflowResult(
                started.executionId(),
                started.status(),
                null,
                productId,
                List.of(),
                List.of(),
                null
        );
    }

    @Override
    public Class<StartUpdateSellableProductWorkflowCommand> getCommandType() {
        return StartUpdateSellableProductWorkflowCommand.class;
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
            throw new IllegalStateException("Failed to serialize update-sellable-product workflow input", exception);
        }
    }
}
