package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartCreateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StartCreateSellableProductWorkflowMapper {

    public StartCreateSellableProductWorkflowCommand toCommand(
            String merchantId,
            String actorId,
            CreateSellableProductRequest request
    ) {
        CreateSellableProductInput input = toWorkflowInput(merchantId, actorId, request);
        return new StartCreateSellableProductWorkflowCommand(
                merchantId,
                actorId,
                request.idempotencyKey(),
                input
        );
    }

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "actorId", source = "actorId")
    @Mapping(target = "product", source = "request.product")
    @Mapping(target = "variantTypes", source = "request.variantTypes")
    @Mapping(target = "pricingLines", source = "request.pricingLines")
    @Mapping(target = "inventoryLines", source = "request.inventoryLines")
    @Mapping(target = "publicationLines", source = "request.publicationLines")
    @Mapping(target = "medias", source = "request.medias")
    @Mapping(target = "descriptions", source = "request.descriptions")
    protected abstract CreateSellableProductInput toWorkflowInput(
            String merchantId,
            String actorId,
            CreateSellableProductRequest request
    );

    public abstract CreateSellableProductResponse toResponse(CreateSellableProductWorkflowResult result);
}
