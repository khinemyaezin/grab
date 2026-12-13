package com.grab.service.merchandising.inventory.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.inventory.AllocateStockHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.DeallocateStockHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.InventoryAvailabilityHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.ReorderSuggestionHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.StockAllocationHttpResponse;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.InventoryAvailabilityHttpMapper;
import com.inventory.application.model.read.GetDiscoveryInventoryFactsQuery;
import com.inventory.application.model.read.GetDiscoveryInventoryFactsResult;
import com.inventory.application.model.read.GetReorderSuggestionResult;
import com.inventory.application.model.read.GetReorderSuggestionsQuery;
import com.inventory.application.model.write.AllocateStockCommand;
import com.inventory.application.model.write.AllocateStockResult;
import com.inventory.application.model.write.DeallocateStockCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/inventory/availability")
public class InventoryAvailabilityHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final InventoryAvailabilityHttpMapper mapper;

    public InventoryAvailabilityHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            InventoryAvailabilityHttpMapper mapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.mapper = mapper;
    }

    @GetMapping("/facts")
    public ResponseEntity<InventoryAvailabilityHttpResponse> findDiscoveryFacts(
            @RequestParam(required = false) String merchantId,
            @RequestParam String sku,
            @RequestParam(required = false) String salesChannelId) {
        GetDiscoveryInventoryFactsQuery query = mapper.toFactsQuery(merchantId, sku, salesChannelId);
        GetDiscoveryInventoryFactsResult result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(mapper.toFactsResponse(result));
    }

    @PostMapping("/allocate")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<StockAllocationHttpResponse> allocateStock(@RequestBody AllocateStockHttpRequest request) {
        AllocateStockCommand command = mapper.toAllocateCommand(request);
        AllocateStockResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(mapper.toAllocationResponse(result));
    }

    @PostMapping("/deallocate")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<Void> deallocateStock(@RequestBody DeallocateStockHttpRequest request) {
        DeallocateStockCommand command = mapper.toDeallocateCommand(request);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reorder-suggestions")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<List<ReorderSuggestionHttpResponse>> listReorderSuggestions(
            @RequestParam(required = false) String merchantId,
            @RequestParam(required = false) String locationId,
            @RequestParam(required = false) String sku) {
        GetReorderSuggestionsQuery query = mapper.toReorderQuery(merchantId, locationId, sku);
        List<GetReorderSuggestionResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(mapper::toReorderResponse).toList());
    }
}
