package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.CategoryResult;
import com.catalog.application.model.read.GetCategoryQuery;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCategoryHttpMapper {

    public GetCategoryQuery toQuery(String categoryId) {
        return categoryId != null ? new GetCategoryQuery(categoryId) : null;
    }

    public abstract CatalogCategoryHttpResponse toResponse(CategoryResult result);
}
