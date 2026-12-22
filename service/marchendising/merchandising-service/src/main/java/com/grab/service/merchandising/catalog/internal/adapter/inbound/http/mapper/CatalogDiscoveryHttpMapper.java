package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.CatalogPublicationItem;
import com.catalog.application.model.read.FindCatalogVariantSliceQuery;
import com.catalog.application.model.read.FindCatalogVariantSliceResult;
import com.catalog.application.model.read.FindPublishedVariantQuery;
import com.catalog.application.model.read.FindPublishedVariantResult;
import com.catalog.application.model.read.GetCatalogProductFactsQuery;
import com.catalog.application.model.read.GetCatalogProductFactsResult;
import com.catalog.application.model.read.GetCatalogVariantFactsQuery;
import com.catalog.application.model.read.GetProductResult;
import com.catalog.application.model.read.ListCatalogPublicationsQuery;
import com.catalog.application.model.read.ListPublishedProductChannelsAfterQuery;
import com.catalog.application.model.read.ListPublishedProductChannelsBySkuQuery;
import com.catalog.application.model.read.ListPublishedProductChannelsForSalesChannelAfterQuery;
import com.catalog.application.model.read.PublishedProductChannel;
import com.grab.framework.id.Id;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantSliceHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductChannelPairHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse.ProductOptionHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse.VariantFactsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.PublicationSliceHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CatalogDiscoveryHttpMapper {

    @Autowired
    protected IdMapper idMapper;

    public GetCatalogProductFactsQuery toProductFactsQuery(String productId) {
        return productId != null ? new GetCatalogProductFactsQuery(productId) : null;
    }

    public GetCatalogVariantFactsQuery toVariantFactsQuery(String variantId) {
        return variantId != null ? new GetCatalogVariantFactsQuery(variantId) : null;
    }

    public FindPublishedVariantQuery toPublishedVariantQuery(String variantId, String salesChannelId) {
        return new FindPublishedVariantQuery(variantId, salesChannelId);
    }

    public FindCatalogVariantSliceQuery toVariantSliceQuery(String variantId) {
        return new FindCatalogVariantSliceQuery(variantId);
    }

    public ListCatalogPublicationsQuery toPublicationsQuery() {
        return new ListCatalogPublicationsQuery();
    }

    public ListPublishedProductChannelsAfterQuery toChannelsAfterQuery(
            String productId, String salesChannelId, int limit) {
        Id resolvedProductId = productId != null && !productId.isBlank() ? idMapper.map(productId) : null;
        Id resolvedChannelId = salesChannelId != null && !salesChannelId.isBlank() ? idMapper.map(salesChannelId) : null;
        return new ListPublishedProductChannelsAfterQuery(resolvedProductId, resolvedChannelId, limit);
    }

    public ListPublishedProductChannelsBySkuQuery toChannelsBySkuQuery(String sku) {
        return new ListPublishedProductChannelsBySkuQuery(sku);
    }

    public ListPublishedProductChannelsForSalesChannelAfterQuery toChannelsForSalesChannelQuery(
            String salesChannelId, String afterProductId, int limit) {
        Id resolvedChannelId = salesChannelId != null && !salesChannelId.isBlank() ? idMapper.map(salesChannelId) : null;
        Id resolvedAfterId = afterProductId != null && !afterProductId.isBlank() ? idMapper.map(afterProductId) : null;
        return new ListPublishedProductChannelsForSalesChannelAfterQuery(resolvedChannelId, resolvedAfterId, limit);
    }

    @Mapping(target = "merchantId", source = "sellerId")
    public abstract CatalogVariantSliceHttpResponse toSliceResponse(FindPublishedVariantResult result);

    @Mapping(target = "merchantId", source = "sellerId")
    public abstract CatalogVariantSliceHttpResponse toSliceResponse(FindCatalogVariantSliceResult result);

    public abstract PublicationSliceHttpResponse toPublicationResponse(CatalogPublicationItem item);

    public abstract ProductChannelPairHttpResponse toPairResponse(PublishedProductChannel item);

    public ProductFactsHttpResponse toProductFactsResponse(GetCatalogProductFactsResult result) {
        if (result == null || result.product() == null) {
            return null;
        }
        GetProductResult prod = result.product();
        String categoryId = prod.category() != null ? prod.category().id() : null;

        List<ProductOptionHttpResponse> options = new ArrayList<>();
        if (prod.variantTypes() != null) {
            for (GetProductResult.VariantType vt : prod.variantTypes()) {
                List<String> vals = vt.options() != null
                        ? vt.options().stream().map(GetProductResult.VariantOption::optionName).toList()
                        : List.of();
                options.add(new ProductOptionHttpResponse(vt.typeName(), vals));
            }
        }

        List<VariantFactsHttpResponse> variants = new ArrayList<>();
        if (prod.variants() != null) {
            for (GetProductResult.Variant v : prod.variants()) {
                variants.add(toVariantFacts(result.productId(), v));
            }
        }

        String description = prod.descriptions() != null && !prod.descriptions().isEmpty()
                ? prod.descriptions().get(0).description()
                : null;
        String thumbnail = prod.medias() != null && !prod.medias().isEmpty()
                ? prod.medias().get(0).url()
                : null;

        return new ProductFactsHttpResponse(
                result.productId(),
                result.merchantId(),
                categoryId,
                prod.name(),
                prod.slug(),
                description,
                thumbnail,
                prod.condition(),
                prod.conditionNote(),
                prod.status(),
                options,
                variants
        );
    }

    public VariantFactsHttpResponse toVariantFactsResponse(GetCatalogProductFactsResult result, String variantId) {
        if (result == null || result.product() == null || result.product().variants() == null) {
            return null;
        }
        for (GetProductResult.Variant v : result.product().variants()) {
            if (v.id() != null && v.id().equals(variantId)) {
                return toVariantFacts(result.productId(), v);
            }
        }
        return null;
    }

    private VariantFactsHttpResponse toVariantFacts(String productId, GetProductResult.Variant variant) {
        Map<String, String> optionVals = new LinkedHashMap<>();
        if (variant.variations() != null) {
            for (GetProductResult.Variation variation : variant.variations()) {
                optionVals.put(variation.typeName(), variation.optionName());
            }
        }
        List<String> pubChannelIds = variant.publications() != null
                ? variant.publications().stream().map(GetProductResult.Publication::salesChannelId).toList()
                : List.of();

        return new VariantFactsHttpResponse(
                productId,
                variant.id(),
                variant.sku(),
                variant.barcode(),
                variant.matrixKey(),
                variant.status(),
                variant.manageInventory(),
                optionVals,
                pubChannelIds
        );
    }
}
