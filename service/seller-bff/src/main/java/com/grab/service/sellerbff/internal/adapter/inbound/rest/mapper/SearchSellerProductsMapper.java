package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductSummaryResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.SearchSellerProductsQuery;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductSummaryOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SearchSellerProductsMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "query", source = "query")
    @Mapping(target = "variantStatus", source = "variantStatus")
    @Mapping(target = "categoryId", source = "categoryId")
    @Mapping(target = "productStatus", source = "productStatus")
    @Mapping(target = "page", source = "page")
    @Mapping(target = "size", source = "size")
    public abstract SearchSellerProductsQuery toQuery(
            String merchantId,
            String query,
            String variantStatus,
            String categoryId,
            String productStatus,
            int page,
            int size
    );

    public abstract ProductSummaryResponse toResponse(ProductSummaryOutboundResult result);

    public abstract List<ProductSummaryResponse> toResponseList(List<ProductSummaryOutboundResult> results);
}
