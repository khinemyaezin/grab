package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.UpdateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.VariantOptionHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariantTypeHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateProductRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateVariantRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductSummaryOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.UpdateProductRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantTypeOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CatalogProductHttpClientMapper {

    public abstract CreateProductHttpRequest toCreateRequest(CreateProductRecord record);

    protected abstract CreateProductHttpRequest.CreateVariantHttpRequest toCreateVariant(CreateVariantRecord variant);

    public abstract UpdateProductHttpRequest toUpdateRequest(UpdateProductRecord record);

    public abstract ProductOutboundResult toProductResult(CatalogProductHttpResponse response);

    public abstract VariantOutboundResult toVariantResult(CatalogVariantHttpResponse response);

    public abstract List<ProductSummaryOutboundResult> toSummaryList(List<ProductSummaryHttpResponse> responses);

    public abstract List<VariantTypeOutboundResult> toVariantTypeList(List<VariantTypeHttpResponse> responses);

    public abstract List<VariantOptionOutboundResult> toVariantOptionList(List<VariantOptionHttpResponse> responses);
}
