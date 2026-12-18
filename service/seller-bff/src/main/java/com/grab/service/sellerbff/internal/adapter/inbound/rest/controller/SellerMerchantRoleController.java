package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.SellerMerchantRoleModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerIdentityAdminCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerIdentityAdminQueryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    private final SellerIdentityAdminCommandService commandService;
    private final SellerIdentityAdminQueryService queryService;
    private final SellerMerchantRoleModelAssembler modelAssembler;

    public SellerMerchantRoleController(
            SellerIdentityAdminCommandService commandService,
            SellerIdentityAdminQueryService queryService,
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
            @RequestParam(required = false, defaultValue = "50") Integer size
    ) {
        int resolvedPage = page == null ? 0 : Math.max(page, 0);
        int resolvedSize = size == null ? 50 : Math.max(size, 1);
        Page<RoleResponse> roles = queryService.listRoles(name, resolvedPage, resolvedSize);
        PagedModel<EntityModel<RoleResponse>> model = modelAssembler.listRolesModel(
                roles, merchantId, name, resolvedPage, resolvedSize);
        return ResponseEntity.ok(model);
    }

    @GetMapping("/authorities")
    public ResponseEntity<CollectionModel<EntityModel<SellerAuthorityOptionResponse>>> listAssignableAuthorities(
            @PathVariable String merchantId
    ) {
        List<SellerAuthorityOptionResponse> authorities = queryService.listAssignableAuthorities();
        CollectionModel<EntityModel<SellerAuthorityOptionResponse>> model =
                modelAssembler.listAssignableAuthoritiesModel(authorities, merchantId);
        return ResponseEntity.ok(model);
    }

    @PostMapping
    public ResponseEntity<EntityModel<RoleResponse>> createRole(
            @PathVariable String merchantId,
            @Valid @RequestBody CreateRoleRequest request
    ) {
        RoleResponse created = commandService.createRole(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{roleCode}")
                .buildAndExpand(created.code())
                .toUri();
        EntityModel<RoleResponse> model = modelAssembler.toRoleModel(created, merchantId);
        return ResponseEntity.created(location).body(model);
    }

    @PostMapping("/{roleCode}/authorities/{authorityCode}")
    public ResponseEntity<Void> grantAuthority(
            @PathVariable String merchantId,
            @PathVariable String roleCode,
            @PathVariable String authorityCode
    ) {
        commandService.grantAuthority(roleCode, authorityCode);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{roleCode}/authorities/{authorityCode}")
    public ResponseEntity<Void> revokeAuthority(
            @PathVariable String merchantId,
            @PathVariable String roleCode,
            @PathVariable String authorityCode
    ) {
        commandService.revokeAuthority(roleCode, authorityCode);
        return ResponseEntity.noContent().build();
    }
}
