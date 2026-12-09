package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateVariantPriceSetsWorkflowMapper {

    public abstract CreateVariantPriceSetsBatchCommand toCommand(CreateVariantPriceSetsStepRequest request);

    @Mapping(target = "pricePairs", source = "pairs")
    public abstract CreateVariantPriceSetsStepResult toResponse(CreateVariantPriceSetsBatchResult result);

    protected abstract PricePair toPricePair(
            CreateVariantPriceSetsBatchResult.AssignedPair pair
    );
}
