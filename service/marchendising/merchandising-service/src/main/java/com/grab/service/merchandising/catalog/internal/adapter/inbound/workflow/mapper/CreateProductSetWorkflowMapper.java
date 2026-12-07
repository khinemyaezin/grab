package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.CreateProductSetStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.CreateProductSetStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateProductSetWorkflowMapper {

    public abstract CreateProductSetCommand toCommand(CreateProductSetStepRequest request);

    public abstract CreateProductSetStepResult toResponse(CreateProductSetResult result);

    protected abstract CreateSellableProductResult.ResolvedVariant toResolvedVariant(
            CreateProductSetResult.VariantRef variantRef
    );
}
