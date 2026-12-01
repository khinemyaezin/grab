package com.grab.service.merchandising.pricing.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.contract.http.merchandising.pricing.BatchQuoteHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.BatchQuoteHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceQuoteHttpResponse;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.PricingQuoteHttpMapper;
import com.grab.service.merchandising.pricing.internal.config.PricingReadTransactional;
import com.pricing.application.model.read.QuoteVariantPriceQuery;
import com.pricing.application.model.read.QuoteVariantPriceResult;
import com.pricing.application.model.read.QuoteVariantPricesQuery;
import com.pricing.application.model.read.QuoteVariantPricesResult;
import com.pricing.application.port.inbound.QuoteVariantPriceUseCase;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/pricing/quotes")
public class PricingQuoteHttpAdapter {

    private final QueryBus queryBus;
    private final PricingQuoteHttpMapper mapper;
    private final QuoteVariantPriceUseCase quoteVariantPrice;

    public PricingQuoteHttpAdapter(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            PricingQuoteHttpMapper mapper,
            QuoteVariantPriceUseCase quoteVariantPrice) {
        this.queryBus = queryBus;
        this.mapper = mapper;
        this.quoteVariantPrice = quoteVariantPrice;
    }

    @GetMapping
    @PricingReadTransactional
    public ResponseEntity<PriceQuoteHttpResponse> quote(
            @RequestParam String variantId,
            @RequestParam String currencyCode,
            @RequestParam int quantity,
            @RequestParam(required = false) String salesChannelId,
            @RequestParam(required = false) String regionId) {
        QuoteVariantPriceQuery query = mapper.toQuery(variantId, currencyCode, quantity, salesChannelId, regionId);
        Optional<QuoteVariantPriceResult> result = quoteVariantPrice.execute(query);
        return result.map(mapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/batch")
    public ResponseEntity<BatchQuoteHttpResponse> quoteBatch(@RequestBody BatchQuoteHttpRequest request) {
        QuoteVariantPricesQuery query = mapper.toBatchQuery(request);
        QuoteVariantPricesResult result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(mapper.toBatchResponse(result));
    }
}
