package com.grab.service.sellerbff.internal.command.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.SellableProductStepDescriptors;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.PricePairResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartCreateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.query.handler.GetCreateSellableProductWorkflowQueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetCreateSellableProductWorkflowQuery;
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
                List.of(new CreateSellableProductResult.ResolvedVariant("var-9", "SKU-9")),
                List.of(new CreateSellableProductResult.PricePair("var-9", "SKU-9", "ps-9")),
                List.of("inv-9"),
                List.of(new CreateSellableProductResult.PublishedTarget("var-9", "ch-9"))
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
                        SellableProductStepDescriptors.WORKFLOW_NAME,
                        SellableProductStepDescriptors.WORKFLOW_VERSION,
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
                        "Cap", "cat-1", "NEW", "cap", "ACTIVE",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-9", List.of(), true))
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
        assertThat(captured.get().definitionName()).isEqualTo(SellableProductStepDescriptors.WORKFLOW_NAME);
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
}
