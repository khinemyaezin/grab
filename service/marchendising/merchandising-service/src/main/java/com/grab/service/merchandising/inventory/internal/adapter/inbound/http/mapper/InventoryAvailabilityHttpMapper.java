package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.AllocateStockHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.DeallocateStockHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.InventoryAvailabilityHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.ReorderSuggestionHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockAllocationHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.GetDiscoveryInventoryFactsQuery;
import com.inventory.application.model.read.GetDiscoveryInventoryFactsResult;
import com.inventory.application.model.read.GetReorderSuggestionResult;
import com.inventory.application.model.read.GetReorderSuggestionsQuery;
import com.inventory.application.model.write.AllocateStockCommand;
import com.inventory.application.model.write.AllocateStockResult;
import com.inventory.application.model.write.DeallocateStockCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class InventoryAvailabilityHttpMapper {

    public abstract GetDiscoveryInventoryFactsQuery toFactsQuery(String merchantId, String sku, String salesChannelId);

    public abstract InventoryAvailabilityHttpResponse toFactsResponse(GetDiscoveryInventoryFactsResult result);

    public abstract AllocateStockCommand toAllocateCommand(AllocateStockHttpRequest request);

    public abstract StockAllocationHttpResponse toAllocationResponse(AllocateStockResult result);

    public abstract DeallocateStockCommand toDeallocateCommand(DeallocateStockHttpRequest request);

    public abstract GetReorderSuggestionsQuery toReorderQuery(String merchantId, String locationId, String sku);

    public abstract ReorderSuggestionHttpResponse toReorderResponse(GetReorderSuggestionResult result);
}
