package com.grab.service.sellerbff.internal.command.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateProductVariantWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.StartWorkflowOutboundRequest;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.StartWorkflowOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class StartUpdateProductVariantWorkflowCommandHandler
        implements CommandHandler<StartUpdateProductVariantWorkflowCommand, UpdateProductVariantWorkflowResult> {

    private final SellerWorkflowOutboundPort workflowOutboundPort;
    private final ObjectMapper objectMapper;

    public StartUpdateProductVariantWorkflowCommandHandler(
            SellerWorkflowOutboundPort workflowOutboundPort,
            ObjectMapper objectMapper
    ) {
        this.workflowOutboundPort = workflowOutboundPort;
        this.objectMapper = objectMapper;
    }

    @Override
    public UpdateProductVariantWorkflowResult handle(StartUpdateProductVariantWorkflowCommand command) {
        String idempotencyKey = resolveIdempotencyKey(command.idempotencyKey());
        String inputJson = serializeInput(command.input());
        StartWorkflowOutboundRequest outboundRequest = new StartWorkflowOutboundRequest(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                command.merchantId(),
                inputJson,
                idempotencyKey
        );
        StartWorkflowOutboundResult started = workflowOutboundPort.startWorkflow(outboundRequest);
        String productId = command.input() != null ? command.input().productId() : null;
        String variantId = command.input() != null ? command.input().variantId() : null;
        String sku = command.input() != null ? command.input().sku() : null;
        return new UpdateProductVariantWorkflowResult(
                started.executionId(),
                started.status(),
                null,
                productId,
                variantId,
                sku,
                false,
                null,
                List.of(),
                0,
                false,
                null
        );
    }

    @Override
    public Class<StartUpdateProductVariantWorkflowCommand> getCommandType() {
        return StartUpdateProductVariantWorkflowCommand.class;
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
            throw new IllegalStateException("Failed to serialize update-product-variant workflow input", exception);
        }
    }
}
