package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Locale;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateProductWorkflowMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "name", source = "product.name")
    @Mapping(target = "categoryId", source = "product.categoryId")
    @Mapping(target = "condition", source = "product.condition")
    @Mapping(target = "conditionNote", source = "product.conditionNote")
    @Mapping(target = "slug", source = "product.slug")
    @Mapping(target = "variantSync", source = "product.variantSync")
    @Mapping(target = "status", source = "product.status")
    @Mapping(target = "deferVariantDeletion", constant = "true")
    @Mapping(target = "expectedProductVersion", source = "expectedProductVersion")
    public abstract UpdateProductCommand toCommand(UpdateProductStepRequest request);

    public abstract UpdateProductStepResult toResponse(UpdateProductResult result);

    protected abstract UpdateProductCommand.VariantSync toVariantSync(
            UpdateSellableProductInput.VariantSyncInput variantSync
    );

    protected abstract UpdateProductCommand.Variant toVariant(
            UpdateSellableProductInput.VariantOverrideInput variant
    );

    protected abstract UpdateProductCommand.VariantType toVariantType(
            UpdateSellableProductInput.VariantTypeInput variantType
    );

    protected abstract UpdateProductCommand.VariantOption toVariantOption(
            UpdateSellableProductInput.VariantOptionInput variantOption
    );

    protected abstract ResolvedVariant toResolvedVariant(
            UpdateProductResult.VariantRef variantRef
    );

    protected UpdateProductCommand.VariantSyncIntent toVariantSyncIntent(String intent) {
        if (intent == null || intent.isBlank()) {
            return null;
        }
        String normalized = intent.trim().toUpperCase(Locale.ROOT);
        return UpdateProductCommand.VariantSyncIntent.valueOf(normalized);
    }
}
