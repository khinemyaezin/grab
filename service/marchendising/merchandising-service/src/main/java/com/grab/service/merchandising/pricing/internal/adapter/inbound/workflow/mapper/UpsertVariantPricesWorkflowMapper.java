package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.write.PriceRuleInput;
import com.pricing.application.model.write.UpdateVariantPriceCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpsertVariantPricesWorkflowMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "variantId", source = "line.variantId")
    @Mapping(target = "sku", source = "line.sku")
    @Mapping(target = "title", source = "line.title")
    @Mapping(target = "currencyCode", source = "line.currencyCode")
    @Mapping(target = "amount", source = "line.amount")
    @Mapping(target = "minQuantity", source = "line.minQuantity")
    @Mapping(target = "maxQuantity", source = "line.maxQuantity")
    @Mapping(target = "rules", source = "line.rules")
    public abstract UpdateVariantPriceCommand toCommand(
            String merchantId,
            String productId,
            UpsertVariantPricesStepRequest.PriceAssignmentLine line
    );

    protected abstract PriceRuleInput toRuleInput(
            com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput rule
    );
}
