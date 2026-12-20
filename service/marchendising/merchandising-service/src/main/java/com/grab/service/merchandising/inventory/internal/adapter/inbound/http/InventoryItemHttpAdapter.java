package com.grab.service.merchandising.inventory.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.merchandising.inventory.internal.security.InventoryItemScopeTargetResolver;
import com.grab.service.merchandising.inventory.internal.security.LocationScopeTargetResolver;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.inventory.CreateInventoryItemHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemPageHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockMovementHttpResponse;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.CreateInventoryItemHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.GetInventoryItemHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.GetInventoryMovementHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.SearchInventoryHttpMapper;
import com.inventory.application.model.read.GetInventoryMovementsQuery;
import com.inventory.application.model.read.GetInventoryMovementsResult;
import com.inventory.application.model.read.GetInventoryQuery;
import com.inventory.application.model.read.GetInventoryResult;
import com.inventory.application.model.read.SearchInventoryQuery;
import com.inventory.application.model.read.SearchInventoryResult;
import com.inventory.application.model.write.CreateInventoryCommand;
import com.inventory.application.model.write.InventoryItemResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/inventory/items")
public class InventoryItemHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final CreateInventoryItemHttpMapper createItemMapper;
    private final GetInventoryItemHttpMapper getItemMapper;
    private final GetInventoryMovementHttpMapper getMovementMapper;
    private final SearchInventoryHttpMapper searchInventoryMapper;

    public InventoryItemHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            CreateInventoryItemHttpMapper createItemMapper,
            GetInventoryItemHttpMapper getItemMapper,
            GetInventoryMovementHttpMapper getMovementMapper,
            SearchInventoryHttpMapper searchInventoryMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.createItemMapper = createItemMapper;
        this.getItemMapper = getItemMapper;
        this.getMovementMapper = getMovementMapper;
        this.searchInventoryMapper = searchInventoryMapper;
    }

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<InventoryItemPageHttpResponse> searchInventoryItems(
            @RequestParam(required = false) String merchantId,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) String locationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String variantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        SearchInventoryQuery query = searchInventoryMapper.toQuery(
                merchantId, sku, locationId, status, variantId, page, size);
        Page<SearchInventoryResult> results = queryBus.dispatch(query);
        InventoryItemPageHttpResponse response = searchInventoryMapper.toResponse(results, page, size);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = LocationScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "request.locationId"
    )
    public ResponseEntity<InventoryItemHttpResponse> createInventoryItem(
            @RequestBody CreateInventoryItemHttpRequest request) {
        CreateInventoryCommand command = createItemMapper.toCommand(request);
        InventoryItemResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(createItemMapper.toResponse(result));
    }

    @GetMapping("/{itemId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = InventoryItemScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "itemId"
    )
    public ResponseEntity<InventoryItemHttpResponse> findItemById(@PathVariable String itemId) {
        GetInventoryQuery query = getItemMapper.toQuery(itemId);
        try {
            GetInventoryResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getItemMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/{itemId}/movements/latest")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = InventoryItemScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "itemId"
    )
    public ResponseEntity<StockMovementHttpResponse> findLatestMovement(@PathVariable String itemId) {
        GetInventoryMovementsQuery query = getMovementMapper.toQuery(itemId);
        Page<GetInventoryMovementsResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(getMovementMapper.toResponse(results.getContent().getFirst()));
    }
}
