package com.grab.service.merchandising.inventory.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.merchandising.inventory.internal.security.BinScopeTargetResolver;
import com.grab.service.merchandising.inventory.internal.security.LocationScopeTargetResolver;
import com.grab.service.merchandising.inventory.internal.security.ZoneScopeTargetResolver;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityBinHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityLocationHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityZoneHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.FacilityBinHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationPageHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityZoneHttpResponse;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.InventoryFacilityHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.SearchLocationsHttpMapper;
import com.inventory.application.model.read.GetBinQuery;
import com.inventory.application.model.read.GetBinResult;
import com.inventory.application.model.read.GetLocationQuery;
import com.inventory.application.model.read.GetLocationResult;
import com.inventory.application.model.read.GetZoneQuery;
import com.inventory.application.model.read.GetZoneResult;
import com.inventory.application.model.read.SearchLocationsQuery;
import com.inventory.application.model.read.SearchLocationsResult;
import com.inventory.application.model.write.BinResult;
import com.inventory.application.model.write.CreateBinCommand;
import com.inventory.application.model.write.CreateLocationCommand;
import com.inventory.application.model.write.CreateZoneCommand;
import com.inventory.application.model.write.LocationResult;
import com.inventory.application.model.write.ZoneResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/inventory/facilities")
public class InventoryFacilityHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final InventoryFacilityHttpMapper mapper;
    private final SearchLocationsHttpMapper searchLocationsMapper;

    public InventoryFacilityHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            InventoryFacilityHttpMapper mapper,
            SearchLocationsHttpMapper searchLocationsMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.mapper = mapper;
        this.searchLocationsMapper = searchLocationsMapper;
    }

    @GetMapping("/locations")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<FacilityLocationPageHttpResponse> searchLocations(
            @RequestParam(required = false) String merchantId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        SearchLocationsQuery searchQuery = searchLocationsMapper.toQuery(
                merchantId, query, type, active, page, size);
        Page<SearchLocationsResult> results = queryBus.dispatch(searchQuery);
        FacilityLocationPageHttpResponse response = searchLocationsMapper.toResponse(
                results, merchantId, page, size);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/locations")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<FacilityLocationHttpResponse> createLocation(
            @RequestBody CreateFacilityLocationHttpRequest request) {
        CreateLocationCommand command = mapper.toCreateLocationCommand(request);
        LocationResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toLocationResponse(result));
    }

    @PostMapping("/locations/{locationId}/activate")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = LocationScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "locationId"
    )
    public ResponseEntity<Void> activateLocation(@PathVariable String locationId) {
        commandBus.dispatch(mapper.toActivateLocationCommand(locationId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/locations/{locationId}/deactivate")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = LocationScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "locationId"
    )
    public ResponseEntity<Void> deactivateLocation(@PathVariable String locationId) {
        commandBus.dispatch(mapper.toDeactivateLocationCommand(locationId));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/locations/{locationId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = LocationScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "locationId"
    )
    public ResponseEntity<Void> deleteLocation(@PathVariable String locationId) {
        commandBus.dispatch(mapper.toDeleteLocationCommand(locationId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/locations/{locationId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = LocationScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "locationId"
    )
    public ResponseEntity<FacilityLocationHttpResponse> findLocationById(@PathVariable String locationId) {
        GetLocationQuery query = mapper.toLocationQuery(locationId);
        try {
            GetLocationResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(mapper.toLocationResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @PostMapping("/locations/{locationId}/zones")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = LocationScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "locationId"
    )
    public ResponseEntity<FacilityZoneHttpResponse> createZone(
            @PathVariable String locationId,
            @RequestBody CreateFacilityZoneHttpRequest request) {
        CreateZoneCommand command = mapper.toCreateZoneCommand(locationId, request);
        ZoneResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toZoneResponse(result));
    }

    @PostMapping("/zones/{zoneId}/activate")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = ZoneScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "zoneId"
    )
    public ResponseEntity<Void> activateZone(@PathVariable String zoneId) {
        commandBus.dispatch(mapper.toActivateZoneCommand(zoneId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/zones/{zoneId}/deactivate")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = ZoneScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "zoneId"
    )
    public ResponseEntity<Void> deactivateZone(@PathVariable String zoneId) {
        commandBus.dispatch(mapper.toDeactivateZoneCommand(zoneId));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/zones/{zoneId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = ZoneScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "zoneId"
    )
    public ResponseEntity<Void> deleteZone(@PathVariable String zoneId) {
        commandBus.dispatch(mapper.toDeleteZoneCommand(zoneId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/zones/{zoneId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = ZoneScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "zoneId"
    )
    public ResponseEntity<FacilityZoneHttpResponse> findZoneById(@PathVariable String zoneId) {
        GetZoneQuery query = mapper.toZoneQuery(zoneId);
        try {
            GetZoneResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(mapper.toZoneResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @PostMapping("/zones/{zoneId}/bins")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = ZoneScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "zoneId"
    )
    public ResponseEntity<FacilityBinHttpResponse> createBin(
            @PathVariable String zoneId,
            @RequestBody CreateFacilityBinHttpRequest request) {
        CreateBinCommand command = mapper.toCreateBinCommand(zoneId, request);
        BinResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toBinResponse(result));
    }

    @PostMapping("/bins/{binId}/activate")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = BinScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "binId"
    )
    public ResponseEntity<Void> activateBin(@PathVariable String binId) {
        commandBus.dispatch(mapper.toActivateBinCommand(binId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/bins/{binId}/deactivate")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = BinScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "binId"
    )
    public ResponseEntity<Void> deactivateBin(@PathVariable String binId) {
        commandBus.dispatch(mapper.toDeactivateBinCommand(binId));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/bins/{binId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = BinScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "binId"
    )
    public ResponseEntity<Void> deleteBin(@PathVariable String binId) {
        commandBus.dispatch(mapper.toDeleteBinCommand(binId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/bins/{binId}")
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = BinScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "binId"
    )
    public ResponseEntity<FacilityBinHttpResponse> findBinById(@PathVariable String binId) {
        GetBinQuery query = mapper.toBinQuery(binId);
        try {
            GetBinResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(mapper.toBinResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }
}
