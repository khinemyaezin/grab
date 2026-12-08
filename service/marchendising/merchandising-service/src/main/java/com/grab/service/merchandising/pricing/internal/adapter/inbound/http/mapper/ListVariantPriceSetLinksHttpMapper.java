package com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.pricing.ListVariantPriceSetLinksHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.VariantPriceSetLinkHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.read.ListVariantPriceSetLinksQuery;
import com.pricing.application.model.read.VariantPriceSetLinkResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListVariantPriceSetLinksHttpMapper {

    public ListVariantPriceSetLinksQuery toQuery(ListVariantPriceSetLinksHttpRequest request) {
        List<String> variantIds = request != null && request.variantIds() != null
                ? List.copyOf(request.variantIds())
                : List.of();
        return new ListVariantPriceSetLinksQuery(variantIds);
    }

    public abstract List<VariantPriceSetLinkHttpResponse> toResponse(List<VariantPriceSetLinkResult> results);
}
