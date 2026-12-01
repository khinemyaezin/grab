package com.grab.service.channel.discovery.internal.adapter.inbound.http;

import com.grab.discovery.application.model.read.BuyableOfferResult;
import com.grab.discovery.application.model.read.GetBuyableOfferBySlugQuery;
import com.grab.discovery.application.model.read.ResolveShoppingContextQuery;
import com.grab.discovery.application.model.read.ResolveShoppingContextResult;
import com.grab.discovery.application.model.read.SearchBuyableOffersQuery;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.channel.discovery.internal.adapter.inbound.http.mapper.GetBuyableOfferBySlugHttpMapper;
import com.grab.service.channel.discovery.internal.adapter.inbound.http.mapper.ResolveShoppingContextHttpMapper;
import com.grab.service.channel.discovery.internal.adapter.inbound.http.mapper.SearchBuyableOffersHttpMapper;
import com.grab.service.contract.http.channel.discovery.ResolvedContextHttpResponse;
import com.grab.service.contract.http.channel.discovery.StorefrontOfferHttpResponse;
import com.grab.service.contract.http.channel.discovery.StorefrontSearchHttpRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/storefront-discovery")
public class StorefrontDiscoveryHttpAdapter {

    private final QueryBus queryBus;
    private final SearchBuyableOffersHttpMapper searchMapper;
    private final GetBuyableOfferBySlugHttpMapper getBySlugMapper;
    private final ResolveShoppingContextHttpMapper resolveContextMapper;

    public StorefrontDiscoveryHttpAdapter(
            @Qualifier("channelQueryBus") QueryBus queryBus,
            SearchBuyableOffersHttpMapper searchMapper,
            GetBuyableOfferBySlugHttpMapper getBySlugMapper,
            ResolveShoppingContextHttpMapper resolveContextMapper) {
        this.queryBus = queryBus;
        this.searchMapper = searchMapper;
        this.getBySlugMapper = getBySlugMapper;
        this.resolveContextMapper = resolveContextMapper;
    }

    @PostMapping("/search")
    public ResponseEntity<List<StorefrontOfferHttpResponse>> searchProducts(
            @RequestBody StorefrontSearchHttpRequest request) {
        ResolveShoppingContextQuery ctxQuery = resolveContextMapper.toQuery(
                request.publishableKey(), request.countryCode(), request.locale()
        );
        ResolveShoppingContextResult ctxResult = queryBus.dispatch(ctxQuery);
        if (ctxResult == null || ctxResult.context() == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        SearchBuyableOffersQuery query = searchMapper.toQuery(ctxResult, request);
        Page<BuyableOfferResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.map(searchMapper::toResponse).toList());
    }

    @GetMapping("/products/{slug}")
    public ResponseEntity<StorefrontOfferHttpResponse> findProductBySlug(
            @PathVariable String slug,
            @RequestParam String publishableKey,
            @RequestParam String countryCode,
            @RequestParam(required = false) String locale) {
        ResolveShoppingContextQuery ctxQuery = resolveContextMapper.toQuery(
                publishableKey, countryCode, locale
        );
        ResolveShoppingContextResult ctxResult = queryBus.dispatch(ctxQuery);
        if (ctxResult == null || ctxResult.context() == null) {
            return ResponseEntity.notFound().build();
        }
        GetBuyableOfferBySlugQuery query = new GetBuyableOfferBySlugQuery(
                ctxResult.context(),
                ctxResult.regionServed(),
                slug
        );
        BuyableOfferResult result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(getBySlugMapper.toResponse(result));
    }

    @GetMapping("/context")
    public ResponseEntity<ResolvedContextHttpResponse> resolveShoppingContext(
            @RequestParam String publishableKey,
            @RequestParam String countryCode,
            @RequestParam(required = false) String locale) {
        ResolveShoppingContextQuery ctxQuery = resolveContextMapper.toQuery(
                publishableKey, countryCode, locale
        );
        ResolveShoppingContextResult result = queryBus.dispatch(ctxQuery);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(resolveContextMapper.toResponse(result));
    }
}
