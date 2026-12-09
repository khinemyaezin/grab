package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.FacilityLocationModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateFacilityLocationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityLocationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerInventoryCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerInventoryQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/facilities/locations")
@RequiredArgsConstructor
public class SellerFacilityLocationController {

    private final SellerInventoryCommandService commandService;
    private final SellerInventoryQueryService queryService;
    private final FacilityLocationModelAssembler modelAssembler;

    @PostMapping
    public ResponseEntity<EntityModel<FacilityLocationResponse>> createLocation(
            @Valid @RequestBody CreateFacilityLocationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        FacilityLocationResponse response = commandService.createLocation(
                principal.requiredScopeId(),
                principal.getPlatformUserId(),
                request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(modelAssembler.toCommandModel(response));
    }

    @GetMapping
    public ResponseEntity<PagedModel<EntityModel<FacilityLocationResponse>>> searchLocations(
            @AuthenticationPrincipal SellerSecurityPrincipal principal,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        String merchantId = principal.requiredScopeId();
        int resolvedPage = page != null ? page : 0;
        int resolvedSize = size != null ? size : 20;
        Page<FacilityLocationResponse> locationPage = queryService.searchLocations(
                merchantId, query, type, active, resolvedPage, resolvedSize);
        PagedModel<EntityModel<FacilityLocationResponse>> model = modelAssembler.toPageModel(
                locationPage, query, type, active, resolvedPage, resolvedSize);
        return ResponseEntity.ok(model);
    }

    @GetMapping("/{locationId}")
    public ResponseEntity<EntityModel<FacilityLocationResponse>> getLocation(@PathVariable String locationId) {
        return queryService.getLocation(locationId)
                .map(modelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{locationId}/activate")
    public ResponseEntity<Void> activateLocation(@PathVariable String locationId) {
        commandService.activateLocation(locationId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{locationId}/deactivate")
    public ResponseEntity<Void> deactivateLocation(@PathVariable String locationId) {
        commandService.deactivateLocation(locationId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{locationId}")
    public ResponseEntity<Void> deleteLocation(@PathVariable String locationId) {
        commandService.deleteLocation(locationId);
        return ResponseEntity.noContent().build();
    }
}
