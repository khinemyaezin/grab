package com.grab.service.sellerbff.internal.query.model;

import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityBinOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityZoneOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.ReorderSuggestionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.StockMovementOutboundResult;
import com.grab.framework.cqrs.query.Query;

import java.util.List;
import java.util.Optional;

public final class SellerInventoryQueries {

    private SellerInventoryQueries() {}

    public record GetSellerInventoryItemQuery(
            String itemId
    ) implements Query<Optional<InventoryItemOutboundResult>> {}

    public record GetSellerStockMovementQuery(
            String itemId
    ) implements Query<Optional<StockMovementOutboundResult>> {}

    public record GetSellerLocationQuery(
            String locationId
    ) implements Query<Optional<FacilityLocationOutboundResult>> {}

    public record GetSellerZoneQuery(
            String zoneId
    ) implements Query<Optional<FacilityZoneOutboundResult>> {}

    public record GetSellerBinQuery(
            String binId
    ) implements Query<Optional<FacilityBinOutboundResult>> {}

    public record ListSellerReorderSuggestionsQuery(
            String merchantId,
            String locationId,
            String sku
    ) implements Query<List<ReorderSuggestionOutboundResult>> {}

    public record SearchSellerLocationsQuery(
            String merchantId,
            String query,
            String type,
            Boolean active,
            int page,
            int size
    ) implements Query<FacilityLocationPageOutboundResult> {}

    public record SearchSellerInventoryItemsQuery(
            String merchantId,
            String sku,
            String locationId,
            String status,
            String variantId,
            int page,
            int size
    ) implements Query<InventoryItemPageOutboundResult> {}
}

