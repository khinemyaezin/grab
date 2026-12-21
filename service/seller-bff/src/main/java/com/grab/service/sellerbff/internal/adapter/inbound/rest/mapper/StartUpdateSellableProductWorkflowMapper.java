package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateSellableProductResponse;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StartUpdateSellableProductWorkflowMapper {

    public StartUpdateSellableProductWorkflowCommand toCommand(
            String merchantId,
            String actorId,
            UpdateSellableProductRequest request
    ) {
        UpdateSellableProductInput input = toWorkflowInput(merchantId, actorId, request);
        return new StartUpdateSellableProductWorkflowCommand(
                merchantId,
                actorId,
                request.idempotencyKey(),
                input
        );
    }

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "actorId", source = "actorId")
    @Mapping(target = "productId", source = "request.productId")
    @Mapping(target = "expectedProductVersion", source = "request.expectedProductVersion")
    @Mapping(target = "product", source = "request.product")
    @Mapping(target = "pricingLines", source = "request.pricingLines")
    @Mapping(target = "inventoryLines", source = "request.inventoryLines")
    @Mapping(target = "publicationLines", source = "request.publicationLines")
    @Mapping(target = "unpublishLines", source = "request.unpublishLines")
    @Mapping(target = "medias", source = "request.medias")
    @Mapping(target = "descriptions", source = "request.descriptions")
    protected abstract UpdateSellableProductInput toWorkflowInput(
            String merchantId,
            String actorId,
            UpdateSellableProductRequest request
    );

    public abstract UpdateSellableProductResponse toResponse(UpdateSellableProductWorkflowResult result);
}
