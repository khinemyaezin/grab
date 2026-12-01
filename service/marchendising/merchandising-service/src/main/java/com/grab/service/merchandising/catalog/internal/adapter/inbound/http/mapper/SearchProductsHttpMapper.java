package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.ProductSearchQuery;
import com.catalog.application.model.read.ProductSearchResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.springframework.data.domain.PageRequest;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SearchProductsHttpMapper {

    public ProductSearchQuery toQuery(
            String merchantId,
            String query,
            String variantStatus,
            String categoryId,
            String productStatus,
            int page,
            int size) {
        return new ProductSearchQuery(
                merchantId,
                query,
                variantStatus,
                categoryId,
                productStatus,
                PageRequest.of(page, size)
        );
    }

    public abstract ProductSummaryHttpResponse toResponse(ProductSearchResult result);
}
