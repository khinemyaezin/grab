package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import com.inventory.domain.enums.AdjustmentReason;
import com.merchant.application.security.MerchantScopeManifest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Locale;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AdjustInventoryItemsWorkflowMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "actorId", source = "actorId")
    @Mapping(target = "scopeKey", constant = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    @Mapping(target = "scopeId", source = "merchantId")
    @Mapping(target = "lines", source = "lines")
    public abstract AdjustInventoryItemsBatchCommand toCommand(AdjustInventoryItemsStepRequest request);

    public abstract AdjustInventoryItemsStepResult toResponse(AdjustInventoryItemsBatchResult result);

    protected abstract AdjustInventoryItemsBatchCommand.Line toCommandLine(
            AdjustInventoryItemsStepRequest.AdjustLine line
    );

    protected AdjustmentReason toAdjustmentReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return AdjustmentReason.CORRECTION;
        }
        String normalized = reason.trim().toUpperCase(Locale.ROOT);
        return AdjustmentReason.valueOf(normalized);
    }
}
