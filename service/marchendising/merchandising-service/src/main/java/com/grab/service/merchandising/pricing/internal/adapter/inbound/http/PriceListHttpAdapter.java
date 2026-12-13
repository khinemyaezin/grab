package com.grab.service.merchandising.pricing.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.pricing.CreatePriceListHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PriceListHttpResponse;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.PriceListHttpMapper;
import com.pricing.application.model.read.GetPriceListQuery;
import com.pricing.application.model.read.ListPriceListsQuery;
import com.pricing.application.model.write.CreatePriceListCommand;
import com.pricing.application.model.write.PriceListResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/pricing/price-lists")
public class PriceListHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final PriceListHttpMapper mapper;

    public PriceListHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            PriceListHttpMapper mapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.mapper = mapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<PriceListHttpResponse> createPriceList(@RequestBody CreatePriceListHttpRequest request) {
        CreatePriceListCommand command = mapper.toCommand(request);
        PriceListResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(result));
    }

    @GetMapping("/{priceListId}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<PriceListHttpResponse> findPriceListById(@PathVariable String priceListId) {
        GetPriceListQuery query = mapper.toQuery(priceListId);
        try {
            PriceListResult result = queryBus.dispatch(query);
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

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY)
    public ResponseEntity<List<PriceListHttpResponse>> listPriceLists() {
        ListPriceListsQuery query = mapper.toListQuery();
        List<PriceListResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(mapper::toResponse).toList());
    }
}
