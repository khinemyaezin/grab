package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetStorefrontHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListStorefrontsByMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ResolveStorefrontBySlugHttpMapper;
import com.grab.service.account.merchant.internal.security.StorefrontScopeTargetResolver;
import com.grab.service.contract.http.account.merchant.PublicStorefrontHttpResponse;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.merchant.application.model.read.PublicStorefrontView;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
public class MerchantStorefrontQueryHttpAdapter {

    private final QueryBus queryBus;
    private final GetStorefrontHttpMapper getStorefrontMapper;
    private final ListStorefrontsByMerchantHttpMapper listStorefrontsMapper;
    private final ResolveStorefrontBySlugHttpMapper resolveBySlugMapper;

    public MerchantStorefrontQueryHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GetStorefrontHttpMapper getStorefrontMapper,
            ListStorefrontsByMerchantHttpMapper listStorefrontsMapper,
            ResolveStorefrontBySlugHttpMapper resolveBySlugMapper
    ) {
        this.queryBus = queryBus;
        this.getStorefrontMapper = getStorefrontMapper;
        this.listStorefrontsMapper = listStorefrontsMapper;
        this.resolveBySlugMapper = resolveBySlugMapper;
    }

    @GetMapping("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> findStorefrontById(
            @PathVariable String merchantId,
            @PathVariable String storefrontId
    ) {
        try {
            StorefrontResult result = queryBus.dispatch(getStorefrontMapper.toQuery(storefrontId, merchantId));
            return result == null
                    ? ResponseEntity.notFound().build()
                    : ResponseEntity.ok(getStorefrontMapper.toResponse(result));
        } catch (DomainException exception) {
            if (exception.getMessageSource() != null && exception.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw exception;
        }
    }

    @GetMapping("/internal/v1/merchants/{merchantId}/storefronts")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<List<StorefrontHttpResponse>> listStorefrontsByMerchant(@PathVariable String merchantId) {
        List<StorefrontResult> results = queryBus.dispatch(listStorefrontsMapper.toQuery(merchantId));
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(listStorefrontsMapper::toResponse).toList());
    }

    @GetMapping("/internal/v1/storefronts/by-slug/{slug}")
    public ResponseEntity<PublicStorefrontHttpResponse> findPublicBySlug(@PathVariable String slug) {
        Optional<PublicStorefrontView> result = queryBus.dispatch(resolveBySlugMapper.toQuery(slug));
        return result.map(resolveBySlugMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
