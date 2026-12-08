package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.GenerateVariationMatrixQuery;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariationMatrixOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariationMatrixRequestRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GenerateVariationMatrixQueryHandler
        implements QueryHandler<GenerateVariationMatrixQuery, VariationMatrixOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public VariationMatrixOutboundResult handle(GenerateVariationMatrixQuery query) {
        VariationMatrixRequestRecord request = new VariationMatrixRequestRecord(
                query.variants(),
                query.variantTypes()
        );
        return catalogOutboundPort.generateVariationMatrix(request);
    }

    @Override
    public Class<GenerateVariationMatrixQuery> getQueryType() {
        return GenerateVariationMatrixQuery.class;
    }
}
