package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.SearchSellerLocationsQuery;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.SearchLocationsRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SearchSellerLocationsQueryHandler
        implements QueryHandler<SearchSellerLocationsQuery, FacilityLocationPageOutboundResult> {

    private final SellerInventoryOutboundPort inventoryOutboundPort;

    @Override
    public FacilityLocationPageOutboundResult handle(SearchSellerLocationsQuery query) {
        SearchLocationsRecord record = new SearchLocationsRecord(
                query.merchantId(),
                query.query(),
                query.type(),
                query.active(),
                query.page(),
                query.size()
        );
        return inventoryOutboundPort.searchLocations(record);
    }

    @Override
    public Class<SearchSellerLocationsQuery> getQueryType() {
        return SearchSellerLocationsQuery.class;
    }
}
