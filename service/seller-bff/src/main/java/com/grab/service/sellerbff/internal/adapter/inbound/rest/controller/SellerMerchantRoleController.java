package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.SellerMerchantRoleModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/roles")
public class SellerMerchantRoleController {

    private final SellerMerchantCommandService commandService;
    private final SellerMerchantQueryService queryService;
    private final SellerMerchantRoleModelAssembler modelAssembler;

    public SellerMerchantRoleController(
            SellerMerchantCommandService commandService,
            SellerMerchantQueryService queryService,
            SellerMerchantRoleModelAssembler modelAssembler
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.modelAssembler = modelAssembler;
    }

    @GetMapping
    public ResponseEntity<PagedModel<EntityModel<RoleResponse>>> listRoles(
            @PathVariable String merchantId,
            @RequestParam(required = false, defaultValue = "") String name,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "50") Integer size,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        int resolvedPage = page == null ? 0 : Math.max(page, 0);
        int resolvedSize = size == null ? 50 : Math.max(size, 1);
        String scopeKey = resolveScopeKey(principal);
        String scopeId = resolveScopeId(principal);
        Page<RoleResponse> roles = queryService.listRoles(merchantId, name, resolvedPage, resolvedSize, scopeKey, scopeId);
        PagedModel<EntityModel<RoleResponse>> model = modelAssembler.listRolesModel(
                roles, merchantId, name, resolvedPage, resolvedSize);
        return ResponseEntity.ok(model);
    }

    @GetMapping("/authorities")
    public ResponseEntity<CollectionModel<EntityModel<SellerAuthorityOptionResponse>>> listAssignableAuthorities(
            @PathVariable String merchantId
    ) {
        List<SellerAuthorityOptionResponse> authorities = queryService.listAssignableAuthorities(merchantId);
        CollectionModel<EntityModel<SellerAuthorityOptionResponse>> model =
                modelAssembler.listAssignableAuthoritiesModel(authorities, merchantId);
        return ResponseEntity.ok(model);
    }

    @PostMapping
    public ResponseEntity<EntityModel<RoleResponse>> createRole(
            @PathVariable String merchantId,
            @Valid @RequestBody CreateRoleRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String scopeKey = resolveScopeKey(principal);
        String scopeId = resolveScopeId(principal);
        RoleResponse created = commandService.createRole(merchantId, request, scopeKey, scopeId);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{roleCode}")
                .buildAndExpand(created.code())
                .toUri();
        EntityModel<RoleResponse> model = modelAssembler.toRoleModel(created, merchantId);
        return ResponseEntity.created(location).body(model);
    }

    @PutMapping("/{roleCode}")
    public ResponseEntity<EntityModel<RoleResponse>> updateRole(
            @PathVariable String merchantId,
            @PathVariable String roleCode,
            @Valid @RequestBody UpdateRoleRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String scopeKey = resolveScopeKey(principal);
        String scopeId = resolveScopeId(principal);
        RoleResponse updated = commandService.updateRole(merchantId, roleCode, request, scopeKey, scopeId);
        EntityModel<RoleResponse> model = modelAssembler.toRoleModel(updated, merchantId);
        return ResponseEntity.ok(model);
    }

    @DeleteMapping("/{roleCode}")
    public ResponseEntity<Void> removeRole(
            @PathVariable String merchantId,
            @PathVariable String roleCode,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String scopeKey = resolveScopeKey(principal);
        String scopeId = resolveScopeId(principal);
        commandService.removeRole(merchantId, roleCode, scopeKey, scopeId);
        return ResponseEntity.noContent().build();
    }

    private static String resolveScopeKey(SellerSecurityPrincipal principal) {
        return principal == null ? null : principal.getScopeKey().orElse(null);
    }

    private static String resolveScopeId(SellerSecurityPrincipal principal) {
        return principal == null ? null : principal.getScopeId().orElse(null);
    }
}
