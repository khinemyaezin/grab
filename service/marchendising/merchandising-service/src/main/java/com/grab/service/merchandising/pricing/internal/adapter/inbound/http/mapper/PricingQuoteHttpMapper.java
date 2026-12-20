package com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.pricing.BatchQuoteHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.BatchQuoteHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceQuoteHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.read.QuoteVariantPriceQuery;
import com.pricing.application.model.read.QuoteVariantPriceResult;
import com.pricing.application.model.read.QuoteVariantPricesQuery;
import com.pricing.application.model.read.QuoteVariantPricesResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class PricingQuoteHttpMapper {

    public abstract QuoteVariantPriceQuery toQuery(
            String variantId,
            String currencyCode,
            int quantity,
            String salesChannelId,
            String regionId
    );

    public abstract PriceQuoteHttpResponse toResponse(QuoteVariantPriceResult quote);

    public abstract QuoteVariantPricesQuery toBatchQuery(BatchQuoteHttpRequest request);

    public abstract BatchQuoteHttpResponse toBatchResponse(QuoteVariantPricesResult result);

    protected abstract PriceQuoteHttpResponse toVariantResponse(QuoteVariantPricesResult.VariantQuote quote);
}
