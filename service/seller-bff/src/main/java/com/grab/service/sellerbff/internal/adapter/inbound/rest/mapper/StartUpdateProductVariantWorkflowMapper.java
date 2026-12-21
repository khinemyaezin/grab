package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductVariantRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateProductVariantResponse;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateProductVariantWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StartUpdateProductVariantWorkflowMapper {

    public StartUpdateProductVariantWorkflowCommand toCommand(
            String merchantId,
            String actorId,
            UpdateProductVariantRequest request
    ) {
        UpdateProductVariantInput input = toWorkflowInput(merchantId, actorId, request);
        return new StartUpdateProductVariantWorkflowCommand(
                merchantId,
                actorId,
                request.idempotencyKey(),
                input
        );
    }

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "actorId", source = "actorId")
    @Mapping(target = "productId", source = "request.productId")
    @Mapping(target = "variantId", source = "request.variantId")
    @Mapping(target = "expectedProductVersion", source = "request.expectedProductVersion")
    @Mapping(target = "expectedVariantVersion", source = "request.expectedVariantVersion")
    @Mapping(target = "sku", source = "request.sku")
    @Mapping(target = "manageInventory", source = "request.manageInventory")
    @Mapping(target = "price", source = "request.price")
    @Mapping(target = "inventoryLines", source = "request.inventoryLines")
    @Mapping(target = "publishSalesChannelIds", source = "request.publishSalesChannelIds")
    @Mapping(target = "unpublishSalesChannelIds", source = "request.unpublishSalesChannelIds")
    protected abstract UpdateProductVariantInput toWorkflowInput(
            String merchantId,
            String actorId,
            UpdateProductVariantRequest request
    );

    public abstract UpdateProductVariantResponse toResponse(UpdateProductVariantWorkflowResult result);
}
