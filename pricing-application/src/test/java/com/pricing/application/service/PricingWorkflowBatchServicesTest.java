package com.pricing.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.pricing.application.model.write.CreateVariantPriceAssignmentResult;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PricingWorkflowBatchServicesTest {

    @Test
    void execute_validBatchAndDelete_delegatesEachLineAndReturnsAssignedPairs() {
        List<String> createdSkus = new ArrayList<>();
        CreateVariantPriceSetsBatchService createService = new CreateVariantPriceSetsBatchService(command -> {
            createdSkus.add(command.sku());
            return new CreateVariantPriceAssignmentResult("ps-" + command.sku());
        });

        CreateVariantPriceSetsBatchCommand command = new CreateVariantPriceSetsBatchCommand(
                "merchant-1",
                "prod-1",
                List.of(
                        new CreateVariantPriceSetsBatchCommand.Line(
                                "var-1", "SKU-1", "Base", "USD", BigDecimal.TEN, 1, 5, List.of()
                        ),
                        new CreateVariantPriceSetsBatchCommand.Line(
                                "var-2", "SKU-2", "Base", "USD", BigDecimal.ONE, null, null, List.of()
                        )
                )
        );
        CreateVariantPriceSetsBatchResult result = createService.execute(command);
        assertThat(createdSkus).containsExactly("SKU-1", "SKU-2");
        assertThat(result.pairs()).containsExactly(
                new CreateVariantPriceSetsBatchResult.AssignedPair("var-1", "SKU-1", "ps-SKU-1"),
                new CreateVariantPriceSetsBatchResult.AssignedPair("var-2", "SKU-2", "ps-SKU-2")
        );

        List<String> deletedIds = new ArrayList<>();
        DeletePriceSetsBatchService deleteService = new DeletePriceSetsBatchService(
                deleteCommand -> {
                    Id priceSetId = deleteCommand.priceSetId();
                    String idValue = priceSetId.getValue();
                    deletedIds.add(idValue);
                    return null;
                }
        );
        List<Id> ids = List.of(new CommonId("ps-SKU-1"), new CommonId("ps-SKU-2"));
        deleteService.execute(new DeletePriceSetsBatchCommand(ids));
        assertThat(deletedIds).containsExactly("ps-SKU-1", "ps-SKU-2");
    }
}
