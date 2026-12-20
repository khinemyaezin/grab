package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RevertVariantPricesUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.write.PriceRuleInput;
import com.pricing.application.model.write.RevertVariantPricesBatchCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RevertVariantPricesWorkflowMapper {

    public abstract RevertVariantPricesBatchCommand toCommand(RevertVariantPricesUndo undoPayload);

    protected abstract RevertVariantPricesBatchCommand.Entry toCommandEntry(
            UpsertVariantPricesStepResult.PriceCompensationEntry entry
    );

    protected abstract PriceRuleInput toAppRuleInput(
            com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput rule
    );
}
