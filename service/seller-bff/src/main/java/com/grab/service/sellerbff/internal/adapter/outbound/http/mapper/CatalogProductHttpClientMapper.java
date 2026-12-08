package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.CreateProductMediaUploadHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.CreateStagedMediaUploadHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ModerateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ModerateProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductDescriptionsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaUploadHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryPageHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ReplaceProductDescriptionsHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ReplaceProductMediaHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.SetVariantMediaHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.SetVariantMediaHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.UpdateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.VariantOptionHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariantTypeHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateProductMediaUploadRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateProductRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateStagedMediaUploadRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateVariantRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ModerateProductRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductDescriptionsOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaUploadOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductModerationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductSummaryOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductSummaryPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ReplaceProductDescriptionsRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ReplaceProductMediaRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.UpdateProductRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantTypeOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariationMatrixOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariationMatrixRequestRecord;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CatalogProductHttpClientMapper {

    public abstract CreateProductHttpRequest toCreateRequest(CreateProductRecord record);

    protected abstract CreateProductHttpRequest.CreateVariantHttpRequest toCreateVariant(CreateVariantRecord variant);

    public abstract UpdateProductHttpRequest toUpdateRequest(UpdateProductRecord record);

    public abstract CreateStagedMediaUploadHttpRequest toCreateStagedMediaUploadRequest(
            CreateStagedMediaUploadRecord record
    );

    public abstract CreateProductMediaUploadHttpRequest toCreateProductMediaUploadRequest(
            CreateProductMediaUploadRecord record
    );

    public abstract ProductMediaUploadOutboundResult toMediaUploadResult(ProductMediaUploadHttpResponse response);

    public abstract ReplaceProductMediaHttpRequest toReplaceProductMediaRequest(ReplaceProductMediaRecord record);

    public abstract ProductMediaOutboundResult toProductMediaResult(ProductMediaHttpResponse response);

    public abstract ReplaceProductDescriptionsHttpRequest toReplaceDescriptionsRequest(
            ReplaceProductDescriptionsRecord record
    );

    public abstract ProductDescriptionsOutboundResult toProductDescriptionsResult(
            ProductDescriptionsHttpResponse response
    );

    public abstract SetVariantMediaHttpRequest toSetVariantMediaRequest(SetVariantMediaRecord record);

    public abstract SetVariantMediaOutboundResult toSetVariantMediaResult(SetVariantMediaHttpResponse response);

    public abstract ModerateProductHttpRequest toModerateProductRequest(ModerateProductRecord record);

    public abstract ProductModerationOutboundResult toProductModerationResult(ModerateProductHttpResponse response);

    public abstract VariationMatrixHttpRequest toVariationMatrixRequest(VariationMatrixRequestRecord request);

    public abstract VariationMatrixOutboundResult toVariationMatrixResult(VariationMatrixHttpResponse response);

    public abstract ProductOutboundResult toProductResult(CatalogProductHttpResponse response);

    public abstract VariantOutboundResult toVariantResult(CatalogVariantHttpResponse response);

    public abstract ProductSummaryPageOutboundResult toSummaryPageResult(ProductSummaryPageHttpResponse response);

    public abstract List<ProductSummaryOutboundResult> toSummaryList(List<ProductSummaryHttpResponse> responses);

    public abstract List<VariantTypeOutboundResult> toVariantTypeList(List<VariantTypeHttpResponse> responses);

    public abstract List<VariantOptionOutboundResult> toVariantOptionList(List<VariantOptionHttpResponse> responses);
}
