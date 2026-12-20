package com.grab.service.merchandising.pricing.internal.adapter.inbound.http;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.merchandising.pricing.internal.security.PriceSetScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.pricing.CalculatePriceHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.CalculatedPriceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.CreatePricePreferenceHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.ListVariantPriceSetLinksHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PricePreferenceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceSetHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.VariantPriceSetLinkHttpResponse;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.ListVariantPriceSetLinksHttpMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.PriceSetHttpMapper;
import com.pricing.application.model.read.CalculatePricesQuery;
import com.pricing.application.model.read.CalculatedPriceSetResult;
import com.pricing.application.model.read.GetPricePreferenceQuery;
import com.pricing.application.model.read.GetPriceSetQuery;
import com.pricing.application.model.read.ListVariantPriceSetLinksQuery;
import com.pricing.application.model.read.VariantPriceSetLinkResult;
import com.pricing.application.model.write.CreatePricePreferenceCommand;
import com.pricing.application.model.write.CreatePriceSetCommand;
import com.pricing.application.model.write.CreatePriceSetResult;
import com.pricing.application.model.write.PricePreferenceResult;
import com.pricing.application.model.write.PriceSetResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/pricing")
public class PriceSetHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final PriceSetHttpMapper mapper;
    private final ListVariantPriceSetLinksHttpMapper listVariantPriceSetLinksMapper;

    public PriceSetHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            PriceSetHttpMapper mapper,
            ListVariantPriceSetLinksHttpMapper listVariantPriceSetLinksMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.mapper = mapper;
        this.listVariantPriceSetLinksMapper = listVariantPriceSetLinksMapper;
    }

    @PostMapping("/variant-price-links")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<List<VariantPriceSetLinkHttpResponse>> listVariantPriceLinks(
            @RequestBody ListVariantPriceSetLinksHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        ListVariantPriceSetLinksQuery query = listVariantPriceSetLinksMapper.toQuery(request);
        List<VariantPriceSetLinkResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<VariantPriceSetLinkHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<VariantPriceSetLinkHttpResponse> response = listVariantPriceSetLinksMapper.toResponse(results);
        List<VariantPriceSetLinkHttpResponse> scopedResponse = filterByMerchantScope(response, actor);
        return ResponseEntity.ok(scopedResponse);
    }

    @PostMapping("/price-sets")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<PriceSetHttpResponse> createPriceSet() {
        CreatePriceSetCommand command = mapper.toCreatePriceSetCommand();
        CreatePriceSetResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(result));
    }

    @GetMapping("/price-sets/{priceSetId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            resourceType = PriceSetScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "priceSetId"
    )
    public ResponseEntity<PriceSetHttpResponse> findPriceSetById(@PathVariable String priceSetId) {
        GetPriceSetQuery query = mapper.toGetPriceSetQuery(priceSetId);
        try {
            PriceSetResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(mapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @PostMapping("/calculate")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<List<CalculatedPriceHttpResponse>> calculatePrices(
            @RequestBody CalculatePriceHttpRequest request) {
        CalculatePricesQuery query = mapper.toCalculateQuery(request);
        List<CalculatedPriceSetResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(mapper::toCalculatedResponse).toList());
    }

    @PostMapping("/preferences")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<PricePreferenceHttpResponse> createPricePreference(
            @RequestBody CreatePricePreferenceHttpRequest request) {
        CreatePricePreferenceCommand command = mapper.toCreatePreferenceCommand(request);
        PricePreferenceResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toPreferenceResponse(result));
    }

    @GetMapping("/preferences/{preferenceId}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<PricePreferenceHttpResponse> findPricePreferenceById(@PathVariable String preferenceId) {
        GetPricePreferenceQuery query = mapper.toGetPreferenceQuery(preferenceId);
        try {
            PricePreferenceResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(mapper.toPreferenceResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    private static List<VariantPriceSetLinkHttpResponse> filterByMerchantScope(
            List<VariantPriceSetLinkHttpResponse> responses,
            AuthenticatedActor actor) {
        if (actor == null || actor.accessContext() == null) {
            return List.of();
        }
        AccessContext accessContext = actor.accessContext();
        String scopeKey = accessContext.scopeKey();
        if ("global".equalsIgnoreCase(scopeKey)) {
            return responses;
        }
        String actorScopeId = accessContext.scopeId();
        return responses.stream()
                .filter(link -> actorScopeId != null && actorScopeId.equals(link.merchantId()))
                .toList();
    }
}
