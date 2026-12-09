package com.grab.service.sellerbff.internal.query.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.PricePairResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateProductVariantWorkflowQuery;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.WorkflowExecutionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort.WorkflowNodeOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class GetUpdateProductVariantWorkflowQueryHandler
        implements QueryHandler<GetUpdateProductVariantWorkflowQuery, Optional<UpdateProductVariantWorkflowResult>> {

    private static final Set<String> ACTIVE_NODE_STATUSES = Set.of(
            "ACTIVE",
            "DISPATCHED",
            "RETRY_WAIT",
            "COMPENSATING"
    );

    private final SellerWorkflowOutboundPort workflowOutboundPort;
    private final ObjectMapper objectMapper;

    public GetUpdateProductVariantWorkflowQueryHandler(
            SellerWorkflowOutboundPort workflowOutboundPort,
            ObjectMapper objectMapper
    ) {
        this.workflowOutboundPort = workflowOutboundPort;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<UpdateProductVariantWorkflowResult> handle(GetUpdateProductVariantWorkflowQuery query) {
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
        UpdateProductVariantResult parsedResult = deserializeResult(execution.resultJson());
        String productId = parsedResult != null ? parsedResult.productId() : null;
        String variantId = parsedResult != null ? parsedResult.variantId() : null;
        String sku = parsedResult != null ? parsedResult.sku() : null;
        boolean variantUpdated = parsedResult != null && parsedResult.variantUpdated();
        PricePairResult pricePair = extractPricePair(parsedResult);
        List<String> inventoryItemIds = extractInventoryItemIds(parsedResult);
        int compensatedPriceSetCount = parsedResult != null ? parsedResult.compensatedPriceSetCount() : 0;
        boolean partiallyApplied = parsedResult != null && parsedResult.partiallyApplied();
        String errorMessage = resolveErrorMessage(execution);

        UpdateProductVariantWorkflowResult result = new UpdateProductVariantWorkflowResult(
                execution.executionId(),
                execution.status(),
                currentStep,
                productId,
                variantId,
                sku,
                variantUpdated,
                pricePair,
                inventoryItemIds,
                compensatedPriceSetCount,
                partiallyApplied,
                errorMessage
        );
        return Optional.of(result);
    }

    @Override
    public Class<GetUpdateProductVariantWorkflowQuery> getQueryType() {
        return GetUpdateProductVariantWorkflowQuery.class;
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

    private UpdateProductVariantResult deserializeResult(String resultJson) {
        if (resultJson == null || resultJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(resultJson, UpdateProductVariantResult.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private static PricePairResult extractPricePair(UpdateProductVariantResult result) {
        if (result == null || result.pricePair() == null) {
            return null;
        }
        PricePair pair = result.pricePair();
        return new PricePairResult(pair.variantId(), pair.sku(), pair.priceSetId());
    }

    private static List<String> extractInventoryItemIds(UpdateProductVariantResult result) {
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
