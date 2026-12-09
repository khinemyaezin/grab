package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.SearchSellerInventoryItemsQuery;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.SearchInventoryItemsRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SearchSellerInventoryItemsQueryHandler
        implements QueryHandler<SearchSellerInventoryItemsQuery, InventoryItemPageOutboundResult> {

    private final SellerInventoryOutboundPort inventoryOutboundPort;

    @Override
    public InventoryItemPageOutboundResult handle(SearchSellerInventoryItemsQuery query) {
        SearchInventoryItemsRecord record = new SearchInventoryItemsRecord(
                query.merchantId(),
                query.sku(),
                query.locationId(),
                query.status(),
                query.variantId(),
                query.page(),
                query.size()
        );
        return inventoryOutboundPort.searchItems(record);
    }

    @Override
    public Class<SearchSellerInventoryItemsQuery> getQueryType() {
        return SearchSellerInventoryItemsQuery.class;
    }
}
