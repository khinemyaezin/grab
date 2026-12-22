package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.CategoryLeavesResult;
import com.catalog.application.model.read.CategoryResult;
import com.catalog.application.model.read.GetCategoryLeafNodesByNameQuery;
import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

import java.util.Collections;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCategoryLeavesHttpMapper {

    public GetCategoryLeafNodesByNameQuery toQuery(String name) {
        return toQuery(name, null);
    }

    public GetCategoryLeafNodesByNameQuery toQuery(String name, String listingRestriction) {
        ListingRestriction restriction = (listingRestriction == null || listingRestriction.isBlank())
                ? null
                : ListingRestriction.fromName(listingRestriction);
        return new GetCategoryLeafNodesByNameQuery(name, restriction);
    }

    public List<CatalogCategoryHttpResponse> toResponse(CategoryLeavesResult result) {
        if (result == null || result.leaves() == null) {
            return Collections.emptyList();
        }
        return result.leaves().stream().map(this::toItemResponse).toList();
    }

    public abstract CatalogCategoryHttpResponse toItemResponse(CategoryResult result);
}
