package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.write.AdjustStockCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.domain.enums.AdjustmentReason;
import com.merchant.application.security.MerchantScopeManifest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Locale;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SyncInventoryItemsWorkflowMapper {

    public abstract CreateInventoryItemsBatchCommand toCreateBatchCommand(
            String merchantId,
            String actorId,
            List<SyncInventoryItemsStepRequest.SyncInventoryLine> lines
    );

    @Mapping(target = "variantId", source = "variantId")
    @Mapping(target = "sku", source = "sku")
    @Mapping(target = "locationId", source = "locationId")
    @Mapping(target = "initialQuantity", source = "create.initialQuantity")
    @Mapping(target = "safetyStock", source = "create.safetyStock")
    @Mapping(target = "reorderPoint", source = "create.reorderPoint")
    @Mapping(target = "reorderQuantity", source = "create.reorderQuantity")
    @Mapping(target = "maxStock", source = "create.maxStock")
    protected abstract CreateInventoryItemsBatchCommand.Line toCreateLine(
            SyncInventoryItemsStepRequest.SyncInventoryLine line
    );

    @Mapping(target = "inventoryItemId", source = "line.inventoryItemId")
    @Mapping(target = "newOnHandQuantity", source = "line.adjust.newOnHandQuantity")
    @Mapping(target = "reason", source = "line.adjust.reason")
    @Mapping(target = "createdBy", source = "actorId")
    @Mapping(target = "scopeKey", constant = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    @Mapping(target = "scopeId", source = "merchantId")
    public abstract AdjustStockCommand toAdjustStockCommand(
            String merchantId,
            String actorId,
            SyncInventoryItemsStepRequest.SyncInventoryLine line
    );

    protected AdjustmentReason toAdjustmentReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return AdjustmentReason.CORRECTION;
        }
        String normalized = reason.trim().toUpperCase(Locale.ROOT);
        return AdjustmentReason.valueOf(normalized);
    }
}
