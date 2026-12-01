package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CategoryTreeNodeHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateCategoryHttpRequest;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerCategoryOutboundPort.CategoryNodeOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerCategoryOutboundPort.CategoryOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerCategoryOutboundPort.SaveCategoryRecord;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CategoryHttpClientMapper {

    public abstract CreateCategoryHttpRequest toCreateRequest(SaveCategoryRecord record);

    public abstract CategoryOutboundResult toResult(CatalogCategoryHttpResponse response);

    public abstract List<CategoryOutboundResult> toResultList(List<CatalogCategoryHttpResponse> responses);

    @Mapping(target = "slug", constant = "")
    public abstract CategoryNodeOutboundResult toTreeResult(CategoryTreeNodeHttpResponse response);
}
