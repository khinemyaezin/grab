package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.CategoryNodeResult;
import com.catalog.application.model.read.GetCategoryTreeQuery;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CategoryTreeNodeHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

import java.util.ArrayList;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCategoryTreeHttpMapper {

    public GetCategoryTreeQuery toQuery(String rootCategoryId) {
        return new GetCategoryTreeQuery(rootCategoryId);
    }

    public CategoryTreeNodeHttpResponse toResponse(CategoryNodeResult result) {
        if (result == null) {
            return null;
        }
        List<CategoryTreeNodeHttpResponse> children = new ArrayList<>();
        if (result.children() != null) {
            for (CategoryNodeResult child : result.children()) {
                children.add(toResponse(child));
            }
        }
        return new CategoryTreeNodeHttpResponse(
                result.id(),
                result.name(),
                result.parentId(),
                result.active(),
                result.listingAllowed(),
                result.listingRestriction() != null ? result.listingRestriction().name() : "OPEN",
                children
        );
    }
}
