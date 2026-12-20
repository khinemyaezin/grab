package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.AllocateStockHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityBinHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityLocationHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityZoneHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateInventoryItemHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.DeallocateStockHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.FacilityBinHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationPageHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityZoneHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemPageHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.ReorderSuggestionHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockAllocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockMovementHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.AllocateStockRecord;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.AllocationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.CreateBinRecord;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.CreateItemRecord;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.CreateLocationRecord;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.CreateZoneRecord;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.DeallocateStockRecord;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityBinOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityZoneOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.ReorderSuggestionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.StockMovementOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class InventoryHttpClientMapper {

    @Mapping(target = "createdBy", source = "actorId")
    @Mapping(target = "variantId", ignore = true)
    @Mapping(target = "scopeKey", ignore = true)
    @Mapping(target = "scopeId", ignore = true)
    public abstract CreateInventoryItemHttpRequest toCreateItemRequest(CreateItemRecord record);

    public abstract InventoryItemOutboundResult toItemResult(InventoryItemHttpResponse response);

    public abstract InventoryItemPageOutboundResult toItemPageResult(InventoryItemPageHttpResponse response);

    public abstract StockMovementOutboundResult toMovementResult(StockMovementHttpResponse response);

    @Mapping(target = "createdBy", source = "actorId")
    @Mapping(target = "orderLineId", ignore = true)
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "scopeKey", ignore = true)
    @Mapping(target = "scopeId", ignore = true)
    public abstract AllocateStockHttpRequest toAllocateRequest(AllocateStockRecord record);

    public abstract AllocationOutboundResult toAllocationResult(StockAllocationHttpResponse response);

    @Mapping(target = "createdBy", source = "actorId")
    @Mapping(target = "scopeKey", ignore = true)
    @Mapping(target = "scopeId", ignore = true)
    public abstract DeallocateStockHttpRequest toDeallocateRequest(DeallocateStockRecord record);

    public abstract List<ReorderSuggestionOutboundResult> toReorderList(List<ReorderSuggestionHttpResponse> responses);

    @Mapping(target = "createdBy", source = "actorId")
    public abstract CreateFacilityLocationHttpRequest toCreateLocationRequest(CreateLocationRecord record);

    public abstract FacilityLocationOutboundResult toLocationResult(FacilityLocationHttpResponse response);

    public abstract FacilityLocationPageOutboundResult toLocationPageResult(FacilityLocationPageHttpResponse response);

    @Mapping(target = "scopeKey", ignore = true)
    @Mapping(target = "scopeId", ignore = true)
    public abstract CreateFacilityZoneHttpRequest toCreateZoneRequest(CreateZoneRecord record);

    public abstract FacilityZoneOutboundResult toZoneResult(FacilityZoneHttpResponse response);

    @Mapping(target = "scopeKey", ignore = true)
    @Mapping(target = "scopeId", ignore = true)
    public abstract CreateFacilityBinHttpRequest toCreateBinRequest(CreateBinRecord record);

    public abstract FacilityBinOutboundResult toBinResult(FacilityBinHttpResponse response);
}
