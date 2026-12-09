package com.grab.service.sellerbff.internal.query.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.PricePairResult;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetCreateSellableProductWorkflowQuery;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.WorkflowExecutionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.WorkflowNodeOutboundResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class GetCreateSellableProductWorkflowQueryHandler
        implements QueryHandler<GetCreateSellableProductWorkflowQuery, Optional<CreateSellableProductWorkflowResult>> {

    private static final Set<String> ACTIVE_NODE_STATUSES = Set.of(
            "ACTIVE",
            "DISPATCHED",
            "RETRY_WAIT",
            "COMPENSATING"
    );

    private final SellerWorkflowOutboundPort workflowOutboundPort;
    private final ObjectMapper objectMapper;

    public GetCreateSellableProductWorkflowQueryHandler(
            SellerWorkflowOutboundPort workflowOutboundPort,
            ObjectMapper objectMapper
    ) {
        this.workflowOutboundPort = workflowOutboundPort;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<CreateSellableProductWorkflowResult> handle(GetCreateSellableProductWorkflowQuery query) {
        Optional<WorkflowExecutionOutboundResult> found = workflowOutboundPort.findExecution(
                query.workflowId(),
                query.merchantId()
        );
        if (found.isEmpty()) {
            return Optional.empty();
        }
        WorkflowExecutionOutboundResult execution = found.orElseThrow();
        List<WorkflowNodeOutboundResult> nodes = workflowOutboundPort.listNodes(
                query.workflowId(),
                query.merchantId()
        );
        String currentStep = resolveCurrentStep(nodes);
        CreateSellableProductResult parsedResult = deserializeResult(execution.resultJson());
        String productId = parsedResult != null ? parsedResult.productId() : null;
        List<PricePairResult> pricePairs = extractPricePairs(parsedResult);
        List<String> inventoryItemIds = extractInventoryItemIds(parsedResult);
        String errorMessage = resolveErrorMessage(execution);

        CreateSellableProductWorkflowResult result = new CreateSellableProductWorkflowResult(
                execution.executionId(),
                execution.status(),
                currentStep,
                productId,
                pricePairs,
                inventoryItemIds,
                errorMessage
        );
        return Optional.of(result);
    }

    @Override
    public Class<GetCreateSellableProductWorkflowQuery> getQueryType() {
        return GetCreateSellableProductWorkflowQuery.class;
    }

    private static String resolveCurrentStep(List<WorkflowNodeOutboundResult> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return null;
        }
        for (WorkflowNodeOutboundResult node : nodes) {
            if (node.status() != null && ACTIVE_NODE_STATUSES.contains(node.status())) {
                return node.nodeId();
            }
        }
        return null;
    }

    private CreateSellableProductResult deserializeResult(String resultJson) {
        if (resultJson == null || resultJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(resultJson, CreateSellableProductResult.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private static List<PricePairResult> extractPricePairs(CreateSellableProductResult result) {
        if (result == null || result.pricePairs() == null) {
            return List.of();
        }
        List<PricePairResult> pairs = new ArrayList<>();
        for (PricePair pair : result.pricePairs()) {
            PricePairResult mapped = new PricePairResult(pair.variantId(), pair.sku(), pair.priceSetId());
            pairs.add(mapped);
        }
        return List.copyOf(pairs);
    }

    private static List<String> extractInventoryItemIds(CreateSellableProductResult result) {
        if (result == null || result.inventoryItemIds() == null) {
            return List.of();
        }
        return List.copyOf(result.inventoryItemIds());
    }

    private static String resolveErrorMessage(WorkflowExecutionOutboundResult execution) {
        String errorMessage = execution.errorMessage();
        if (errorMessage != null && !errorMessage.isBlank()) {
            return errorMessage;
        }
        String failureReason = execution.failureReason();
        if (failureReason != null && !failureReason.isBlank()) {
            return failureReason;
        }
        return null;
    }
}
