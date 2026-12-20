package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.read.GetVariantOptionsByNameQuery;
import com.catalog.application.model.read.GetVariantTypesByNameQuery;
import com.catalog.application.model.read.VariantOptionResult;
import com.catalog.application.model.read.VariantTypeResult;
import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.query.QueryBus;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.catalog.VariantOptionHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariantTypeHttpResponse;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.VariantDefinitionHttpMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/catalog/variant-definitions")
public class CatalogVariantDefinitionHttpAdapter {

    private final QueryBus queryBus;
    private final VariantDefinitionHttpMapper mapper;

    public CatalogVariantDefinitionHttpAdapter(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            VariantDefinitionHttpMapper mapper) {
        this.queryBus = queryBus;
        this.mapper = mapper;
    }

    @GetMapping("/types")
    @RequireScope(allowedScopes = {
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
    })
    public ResponseEntity<List<VariantTypeHttpResponse>> listVariantTypes(@RequestParam(required = false) String name) {
        GetVariantTypesByNameQuery query = mapper.toTypesQuery(name);
        VariantTypeResult result = queryBus.dispatch(query);
        if (result == null || result.types() == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(result.types().stream().map(mapper::toTypeResponse).toList());
    }

    @GetMapping("/options")
    @RequireScope(allowedScopes = {
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
    })
    public ResponseEntity<List<VariantOptionHttpResponse>> listVariantOptions(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String variantTypeId) {
        GetVariantOptionsByNameQuery query = mapper.toOptionsQuery(name, variantTypeId);
        VariantOptionResult result = queryBus.dispatch(query);
        if (result == null || result.options() == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(result.options().stream().map(mapper::toOptionResponse).toList());
    }
}
