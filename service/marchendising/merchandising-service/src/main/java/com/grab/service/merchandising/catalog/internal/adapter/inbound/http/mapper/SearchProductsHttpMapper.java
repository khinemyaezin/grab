package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.ProductSearchQuery;
import com.catalog.application.model.read.ProductSearchResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryPageHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;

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
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        return new ProductSearchQuery(
                merchantId,
                query,
                variantStatus,
                categoryId,
                productStatus,
                PageRequest.of(safePage, safeSize)
        );
    }

    public ProductSummaryPageHttpResponse toPageResponse(Page<ProductSearchResult> results, int page, int size) {
        if (results == null) {
            return new ProductSummaryPageHttpResponse(List.of(), page, size, 0L);
        }
        List<ProductSummaryHttpResponse> content = results.getContent().stream()
                .map(this::toResponse)
                .toList();
        return new ProductSummaryPageHttpResponse(
                content,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements()
        );
    }

    public abstract ProductSummaryHttpResponse toResponse(ProductSearchResult result);
}
