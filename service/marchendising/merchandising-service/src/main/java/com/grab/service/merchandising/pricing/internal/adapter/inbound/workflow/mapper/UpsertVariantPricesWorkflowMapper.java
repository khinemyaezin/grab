package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.write.PriceRuleInput;
import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpsertVariantPricesWorkflowMapper {

    public abstract UpsertVariantPricesBatchCommand toCommand(UpsertVariantPricesStepRequest request);

    @Mapping(target = "pricePairs", source = "pairs")
    @Mapping(target = "compensationEntries", source = "compensationEntries")
    public abstract UpsertVariantPricesStepResult toResponse(UpsertVariantPricesBatchResult result);

    protected abstract UpsertVariantPricesBatchCommand.Line toCommandLine(
            UpsertVariantPricesStepRequest.PriceAssignmentLine line
    );

    protected abstract PriceRuleInput toAppRuleInput(
            com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput rule
    );

    protected abstract PricePair toPricePair(
            UpsertVariantPricesBatchResult.AssignedPair pair
    );

    protected abstract UpsertVariantPricesStepResult.PriceCompensationEntry toStepCompensationEntry(
            UpsertVariantPricesBatchResult.CompensationEntry entry
    );

    protected abstract com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput toStepRuleInput(
            PriceRuleInput rule
    );
}
