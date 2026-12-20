package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.CategoryChildrenResult;
import com.catalog.application.model.read.CategoryResult;
import com.catalog.application.model.read.GetCategoryChildrenQuery;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

import java.util.Collections;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCategoryChildrenHttpMapper {

    public GetCategoryChildrenQuery toQuery(String categoryId) {
        return categoryId != null ? new GetCategoryChildrenQuery(categoryId) : null;
    }

    public List<CatalogCategoryHttpResponse> toResponse(CategoryChildrenResult result) {
        if (result == null || result.children() == null) {
            return Collections.emptyList();
        }
        return result.children().stream().map(this::toItemResponse).toList();
    }

    public abstract CatalogCategoryHttpResponse toItemResponse(CategoryResult result);
}
