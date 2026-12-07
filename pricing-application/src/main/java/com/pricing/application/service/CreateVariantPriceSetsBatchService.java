package com.pricing.application.service;

import com.pricing.application.model.write.CreateVariantPriceAssignmentCommand;
import com.pricing.application.model.write.CreateVariantPriceAssignmentResult;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import com.pricing.application.model.write.PriceRuleInput;
import com.pricing.application.port.inbound.CreateVariantPriceAssignmentUseCase;
import com.pricing.application.port.inbound.CreateVariantPriceSetsBatchUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CreateVariantPriceSetsBatchService implements CreateVariantPriceSetsBatchUseCase {

    private final CreateVariantPriceAssignmentUseCase createVariantPriceAssignmentUseCase;

    public CreateVariantPriceSetsBatchService(
            CreateVariantPriceAssignmentUseCase createVariantPriceAssignmentUseCase
    ) {
        this.createVariantPriceAssignmentUseCase = Objects.requireNonNull(
                createVariantPriceAssignmentUseCase,
                "createVariantPriceAssignmentUseCase"
        );
    }

    @Override
    public CreateVariantPriceSetsBatchResult execute(CreateVariantPriceSetsBatchCommand command) {
        String merchantId = command.merchantId();
        String productId = command.productId();
        List<CreateVariantPriceSetsBatchCommand.Line> lines = command.lines();
        List<CreateVariantPriceSetsBatchResult.AssignedPair> pairs = new ArrayList<>();
        if (lines != null) {
            for (CreateVariantPriceSetsBatchCommand.Line line : lines) {
                List<PriceRuleInput> sourceRules = line.rules();
                List<PriceRuleInput> rules = sourceRules == null ? List.of() : List.copyOf(sourceRules);
                CreateVariantPriceAssignmentCommand singleCommand = new CreateVariantPriceAssignmentCommand(
                        line.variantId(),
                        productId,
                        line.sku(),
                        merchantId,
                        line.title(),
                        line.currencyCode(),
                        line.amount(),
                        line.minQuantity(),
                        line.maxQuantity(),
                        rules
                );
                CreateVariantPriceAssignmentResult assigned = createVariantPriceAssignmentUseCase.execute(singleCommand);
                String priceSetId = assigned.priceSetId();
                CreateVariantPriceSetsBatchResult.AssignedPair pair =
                        new CreateVariantPriceSetsBatchResult.AssignedPair(line.variantId(), line.sku(), priceSetId);
                pairs.add(pair);
            }
        }
        List<CreateVariantPriceSetsBatchResult.AssignedPair> immutablePairs = List.copyOf(pairs);
        return new CreateVariantPriceSetsBatchResult(immutablePairs);
    }
}
