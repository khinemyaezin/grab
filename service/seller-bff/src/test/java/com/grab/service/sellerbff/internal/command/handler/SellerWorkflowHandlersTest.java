package com.grab.service.sellerbff.internal.command.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.PricePairResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartCreateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateProductVariantWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.query.handler.GetCreateSellableProductWorkflowQueryHandler;
import com.grab.service.sellerbff.internal.query.handler.GetUpdateProductVariantWorkflowQueryHandler;
import com.grab.service.sellerbff.internal.query.handler.GetUpdateSellableProductWorkflowQueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetCreateSellableProductWorkflowQuery;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateProductVariantWorkflowQuery;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateSellableProductWorkflowQuery;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class SellerWorkflowHandlersTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void startsWorkflowAndReadsCompletedResultWithCurrentStep() throws Exception {
        AtomicReference<SellerWorkflowOutboundPort.StartWorkflowOutboundRequest> captured = new AtomicReference<>();
        CreateSellableProductResult terminalResult = new CreateSellableProductResult(
                "prod-9",
                List.of(new ResolvedVariant("var-9", "SKU-9")),
                List.of(new PricePair("var-9", "SKU-9", "ps-9")),
                List.of("inv-9"),
                List.of(new PublishedTarget("var-9", "ch-9"))
        );
        String resultJson = objectMapper.writeValueAsString(terminalResult);

        SellerWorkflowOutboundPort port = new SellerWorkflowOutboundPort() {
            @Override
            public StartWorkflowOutboundResult startWorkflow(StartWorkflowOutboundRequest request) {
                captured.set(request);
                return new StartWorkflowOutboundResult(
                        "wf-9",
                        request.definitionName(),
                        request.definitionVersion(),
                        "RUNNING",
                        Instant.parse("2026-12-07T00:00:00Z")
                );
            }

            @Override
            public Optional<WorkflowExecutionOutboundResult> findExecution(String executionId, String callerScope) {
                return Optional.of(new WorkflowExecutionOutboundResult(
                        executionId,
                        CreateSellableProductStepDescriptors.WORKFLOW_NAME,
                        CreateSellableProductStepDescriptors.WORKFLOW_VERSION,
                        "COMPLETED",
                        Instant.parse("2026-12-07T00:00:00Z"),
                        Instant.parse("2026-12-07T00:00:05Z"),
                        resultJson,
                        null,
                        null
                ));
            }

            @Override
            public List<WorkflowNodeOutboundResult> listNodes(String executionId, String callerScope) {
                return List.of(
                        new WorkflowNodeOutboundResult("create-product-set", "SUCCEEDED", 1, null),
                        new WorkflowNodeOutboundResult("create-pricing", "DISPATCHED", 1, null)
                );
            }
        };

        StartCreateSellableProductWorkflowCommandHandler startHandler =
                new StartCreateSellableProductWorkflowCommandHandler(port, objectMapper);
        CreateSellableProductInput input = new CreateSellableProductInput(
                "merchant-1",
                "actor-1",
                new CreateSellableProductInput.ProductInput(
                        "Cap", "cat-1", "NEW", null, "cap", "ACTIVE",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-9", null, List.of(), true))
                ),
                List.of(),
                List.of(new CreateSellableProductInput.PricingLineInput(
                        "SKU-9", "Default", "USD", BigDecimal.TEN, null, null, List.of()
                )),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );

        CreateSellableProductWorkflowResult started = startHandler.handle(
                new StartCreateSellableProductWorkflowCommand("merchant-1", "actor-1", null, input)
        );
        assertThat(started.workflowId()).isEqualTo("wf-9");
        assertThat(started.status()).isEqualTo("RUNNING");
        assertThat(captured.get().definitionName()).isEqualTo(CreateSellableProductStepDescriptors.WORKFLOW_NAME);
        assertThat(captured.get().callerScope()).isEqualTo("merchant-1");
        assertThat(captured.get().idempotencyKey()).isNotBlank();

        GetCreateSellableProductWorkflowQueryHandler queryHandler =
                new GetCreateSellableProductWorkflowQueryHandler(port, objectMapper);
        Optional<CreateSellableProductWorkflowResult> queried = queryHandler.handle(
                new GetCreateSellableProductWorkflowQuery("merchant-1", "wf-9")
        );
        assertThat(queried).isPresent();
        CreateSellableProductWorkflowResult value = queried.orElseThrow();
        assertThat(value.workflowId()).isEqualTo("wf-9");
        assertThat(value.status()).isEqualTo("COMPLETED");
        assertThat(value.currentStep()).isEqualTo("create-pricing");
        assertThat(value.productId()).isEqualTo("prod-9");
        assertThat(value.pricePairs()).containsExactly(new PricePairResult("var-9", "SKU-9", "ps-9"));
        assertThat(value.inventoryItemIds()).containsExactly("inv-9");
        assertThat(value.errorMessage()).isNull();
    }

    @Test
    void startsAndQueriesUpdateSellableProductAndUpdateVariantWorkflows() throws Exception {
        AtomicReference<SellerWorkflowOutboundPort.StartWorkflowOutboundRequest> captured = new AtomicReference<>();
        UpdateSellableProductResult updateProductResult = new UpdateSellableProductResult(
                "prod-11",
                List.of(new ResolvedVariant("var-11", "SKU-11")),
                List.of(new PricePair("var-11", "SKU-11", "ps-11")),
                List.of("inv-11"),
                List.of()
        );
        UpdateProductVariantResult updateVariantResult = new UpdateProductVariantResult(
                "prod-11",
                "var-11",
                "SKU-11",
                true,
                new PricePair("var-11", "SKU-11", "ps-11"),
                List.of("inv-11"),
                0,
                false
        );
        String updateProductJson = objectMapper.writeValueAsString(updateProductResult);
        String updateVariantJson = objectMapper.writeValueAsString(updateVariantResult);

        SellerWorkflowOutboundPort port = new SellerWorkflowOutboundPort() {
            @Override
            public StartWorkflowOutboundResult startWorkflow(StartWorkflowOutboundRequest request) {
                captured.set(request);
                return new StartWorkflowOutboundResult(
                        "wf-" + request.definitionName(),
                        request.definitionName(),
                        request.definitionVersion(),
                        "RUNNING",
                        Instant.parse("2026-12-08T00:00:00Z")
                );
            }

            @Override
            public Optional<WorkflowExecutionOutboundResult> findExecution(String executionId, String callerScope) {
                boolean isVariant = executionId.contains("variant");
                return Optional.of(new WorkflowExecutionOutboundResult(
                        executionId,
                        isVariant
                                ? UpdateProductVariantStepDescriptors.WORKFLOW_NAME
                                : UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                        UpdateSellableProductStepDescriptors.WORKFLOW_VERSION,
                        "COMPLETED",
                        Instant.parse("2026-12-08T00:00:00Z"),
                        Instant.parse("2026-12-08T00:00:05Z"),
                        isVariant ? updateVariantJson : updateProductJson,
                        null,
                        null
                ));
            }

            @Override
            public List<WorkflowNodeOutboundResult> listNodes(String executionId, String callerScope) {
                return List.of();
            }
        };

        StartUpdateSellableProductWorkflowCommandHandler startUpdate =
                new StartUpdateSellableProductWorkflowCommandHandler(port, objectMapper);
        UpdateSellableProductInput updateInput = new UpdateSellableProductInput(
                "merchant-1",
                "actor-1",
                "prod-11",
                null,
                new UpdateSellableProductInput.ProductInput("Cap", "cat-1", "NEW", null, "cap", "ACTIVE", null),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                null,
                null
        );
        UpdateSellableProductWorkflowResult startedUpdate = startUpdate.handle(
                new StartUpdateSellableProductWorkflowCommand("merchant-1", "actor-1", "idem-u1", updateInput)
        );
        assertThat(captured.get().definitionName()).isEqualTo(UpdateSellableProductStepDescriptors.WORKFLOW_NAME);
        assertThat(startedUpdate.productId()).isEqualTo("prod-11");

        GetUpdateSellableProductWorkflowQueryHandler getUpdate =
                new GetUpdateSellableProductWorkflowQueryHandler(port, objectMapper);
        UpdateSellableProductWorkflowResult queriedUpdate = getUpdate.handle(
                new GetUpdateSellableProductWorkflowQuery("merchant-1", startedUpdate.workflowId())
        ).orElseThrow();
        assertThat(queriedUpdate.productId()).isEqualTo("prod-11");
        assertThat(queriedUpdate.pricePairs()).containsExactly(new PricePairResult("var-11", "SKU-11", "ps-11"));

        StartUpdateProductVariantWorkflowCommandHandler startVariant =
                new StartUpdateProductVariantWorkflowCommandHandler(port, objectMapper);
        UpdateProductVariantInput variantInput = new UpdateProductVariantInput(
                "merchant-1",
                "actor-1",
                "prod-11",
                "var-11",
                null,
                null,
                "SKU-11",
                null,
                true,
                null,
                List.of(),
                List.of(),
                List.of()
        );
        UpdateProductVariantWorkflowResult startedVariant = startVariant.handle(
                new StartUpdateProductVariantWorkflowCommand("merchant-1", "actor-1", "idem-v1", variantInput)
        );
        assertThat(captured.get().definitionName())
                .isEqualTo(UpdateProductVariantStepDescriptors.WORKFLOW_NAME);
        assertThat(startedVariant.variantId()).isEqualTo("var-11");

        GetUpdateProductVariantWorkflowQueryHandler getVariant =
                new GetUpdateProductVariantWorkflowQueryHandler(port, objectMapper);
        UpdateProductVariantWorkflowResult queriedVariant = getVariant.handle(
                new GetUpdateProductVariantWorkflowQuery("merchant-1", startedVariant.workflowId())
        ).orElseThrow();
        assertThat(queriedVariant.variantUpdated()).isTrue();
        assertThat(queriedVariant.pricePair()).isEqualTo(new PricePairResult("var-11", "SKU-11", "ps-11"));
        assertThat(queriedVariant.inventoryItemIds()).containsExactly("inv-11");
    }
}
