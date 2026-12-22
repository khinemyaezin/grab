package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.SaveCategoryCommand;
import com.catalog.application.model.write.SaveCategoryResult;
import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateCategoryHttpRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SaveCategoryHttpMapper {

    public abstract SaveCategoryCommand toCommand(CreateCategoryHttpRequest request);

    protected ListingRestriction mapListingRestriction(String raw) {
        return ListingRestriction.fromName(raw);
    }

    public CatalogCategoryHttpResponse toResponse(SaveCategoryResult result, CreateCategoryHttpRequest request) {
        if (result == null) {
            return null;
        }
        String restriction = request != null
                ? ListingRestriction.fromName(request.listingRestriction()).name()
                : ListingRestriction.OPEN.name();
        return new CatalogCategoryHttpResponse(
                result.categoryId(),
                request != null ? request.name() : null,
                request != null ? request.parentId() : null,
                request != null && Boolean.TRUE.equals(request.active()),
                request != null && Boolean.TRUE.equals(request.listingAllowed()),
                restriction
        );
    }
}
