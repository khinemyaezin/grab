package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerPricingQueries.ListSellerVariantPriceLinksQuery;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.VariantPriceSetLinkOutboundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ListSellerVariantPriceLinksQueryHandler
        implements QueryHandler<ListSellerVariantPriceLinksQuery, List<VariantPriceSetLinkOutboundResult>> {

    private final SellerPricingOutboundPort pricingOutboundPort;

    @Override
    public List<VariantPriceSetLinkOutboundResult> handle(ListSellerVariantPriceLinksQuery query) {
        return pricingOutboundPort.listVariantPriceLinks(query.variantIds());
    }

    @Override
    public Class<ListSellerVariantPriceLinksQuery> getQueryType() {
        return ListSellerVariantPriceLinksQuery.class;
    }
}
