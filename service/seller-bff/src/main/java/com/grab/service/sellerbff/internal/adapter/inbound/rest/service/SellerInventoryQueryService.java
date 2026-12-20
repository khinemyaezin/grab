package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityBinResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityLocationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityZoneResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.InventoryItemResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReorderSuggestionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StockMovementResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerBinMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerInventoryItemMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerLocationMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerStockMovementMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerZoneMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListSellerReorderSuggestionsMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SearchSellerInventoryItemsMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SearchSellerLocationsMapper;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.GetSellerBinQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.GetSellerInventoryItemQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.GetSellerLocationQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.GetSellerStockMovementQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.GetSellerZoneQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.ListSellerReorderSuggestionsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.SearchSellerInventoryItemsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.SearchSellerLocationsQuery;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityBinOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityZoneOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.ReorderSuggestionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.StockMovementOutboundResult;
import com.grab.framework.cqrs.query.QueryBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SellerInventoryQueryService {

    private final QueryBus queryBus;
    private final GetSellerInventoryItemMapper getItemMapper;
    private final GetSellerStockMovementMapper getMovementMapper;
    private final GetSellerLocationMapper getLocationMapper;
    private final GetSellerZoneMapper getZoneMapper;
    private final GetSellerBinMapper getBinMapper;
    private final ListSellerReorderSuggestionsMapper listReorderSuggestionsMapper;
    private final SearchSellerLocationsMapper searchLocationsMapper;
    private final SearchSellerInventoryItemsMapper searchItemsMapper;

    public SellerInventoryQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetSellerInventoryItemMapper getItemMapper,
            GetSellerStockMovementMapper getMovementMapper,
            GetSellerLocationMapper getLocationMapper,
            GetSellerZoneMapper getZoneMapper,
            GetSellerBinMapper getBinMapper,
            ListSellerReorderSuggestionsMapper listReorderSuggestionsMapper,
            SearchSellerLocationsMapper searchLocationsMapper,
            SearchSellerInventoryItemsMapper searchItemsMapper
    ) {
        this.queryBus = queryBus;
        this.getItemMapper = getItemMapper;
        this.getMovementMapper = getMovementMapper;
        this.getLocationMapper = getLocationMapper;
        this.getZoneMapper = getZoneMapper;
        this.getBinMapper = getBinMapper;
        this.listReorderSuggestionsMapper = listReorderSuggestionsMapper;
        this.searchLocationsMapper = searchLocationsMapper;
        this.searchItemsMapper = searchItemsMapper;
    }

    public Optional<InventoryItemResponse> getItem(String itemIdStr) {
        GetSellerInventoryItemQuery query = getItemMapper.toQuery(itemIdStr);
        Optional<InventoryItemOutboundResult> res = queryBus.dispatch(query);
        return res.map(getItemMapper::toResponse);
    }

    public Optional<StockMovementResponse> getLatestMovement(String itemIdStr) {
        GetSellerStockMovementQuery query = getMovementMapper.toQuery(itemIdStr);
        Optional<StockMovementOutboundResult> res = queryBus.dispatch(query);
        return res.map(getMovementMapper::toResponse);
    }

    public Optional<FacilityLocationResponse> getLocation(String locationIdStr) {
        GetSellerLocationQuery query = getLocationMapper.toQuery(locationIdStr);
        Optional<FacilityLocationOutboundResult> res = queryBus.dispatch(query);
        return res.map(getLocationMapper::toResponse);
    }

    public Optional<FacilityZoneResponse> getZone(String zoneIdStr) {
        GetSellerZoneQuery query = getZoneMapper.toQuery(zoneIdStr);
        Optional<FacilityZoneOutboundResult> res = queryBus.dispatch(query);
        return res.map(getZoneMapper::toResponse);
    }

    public Optional<FacilityBinResponse> getBin(String binIdStr) {
        GetSellerBinQuery query = getBinMapper.toQuery(binIdStr);
        Optional<FacilityBinOutboundResult> res = queryBus.dispatch(query);
        return res.map(getBinMapper::toResponse);
    }

    public List<ReorderSuggestionResponse> listReorderSuggestions(String merchantIdStr, String locationIdStr, String sku) {
        ListSellerReorderSuggestionsQuery query = listReorderSuggestionsMapper.toQuery(merchantIdStr, locationIdStr, sku);
        List<ReorderSuggestionOutboundResult> results = queryBus.dispatch(query);
        return listReorderSuggestionsMapper.toResponse(results);
    }

    public Page<FacilityLocationResponse> searchLocations(
            String merchantId,
            String query,
            String type,
            Boolean active,
            int page,
            int size) {
        SearchSellerLocationsQuery searchQuery = searchLocationsMapper.toQuery(
                merchantId, query, type, active, page, size);
        FacilityLocationPageOutboundResult result = queryBus.dispatch(searchQuery);
        List<FacilityLocationResponse> content = result != null && result.content() != null
                ? searchLocationsMapper.toResponse(result.content())
                : List.of();
        long totalElements = result != null ? result.totalElements() : content.size();
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        return new PageImpl<>(content, PageRequest.of(safePage, safeSize), totalElements);
    }

    public Page<InventoryItemResponse> searchItems(
            String merchantId,
            String sku,
            String locationId,
            String status,
            String variantId,
            int page,
            int size) {
        SearchSellerInventoryItemsQuery searchQuery = searchItemsMapper.toQuery(
                merchantId, sku, locationId, status, variantId, page, size);
        InventoryItemPageOutboundResult result = queryBus.dispatch(searchQuery);
        List<InventoryItemResponse> content = result != null && result.content() != null
                ? searchItemsMapper.toResponse(result.content())
                : List.of();
        long totalElements = result != null ? result.totalElements() : content.size();
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        return new PageImpl<>(content, PageRequest.of(safePage, safeSize), totalElements);
    }
}
