package com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.pricing.CreatePriceListHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PriceListHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.read.GetPriceListQuery;
import com.pricing.application.model.read.ListPriceListsQuery;
import com.pricing.application.model.write.CreatePriceListCommand;
import com.pricing.application.model.write.PriceListResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class PriceListHttpMapper {

    public abstract CreatePriceListCommand toCommand(CreatePriceListHttpRequest request);

    public abstract GetPriceListQuery toQuery(String priceListId);

    public ListPriceListsQuery toListQuery() {
        return new ListPriceListsQuery();
    }

    public abstract PriceListHttpResponse toResponse(PriceListResult result);
}
