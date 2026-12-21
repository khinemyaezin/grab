package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListSellerStorefrontsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.StorefrontOverviewResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public abstract class ListSellerStorefrontsMapper {

    public abstract ListSellerStorefrontsQuery toQuery(String merchantId);

    public abstract List<StorefrontResponse> toResponse(List<StorefrontOverviewResult> results);

    @Mapping(target = "storefrontId", source = "storefront.storefrontId")
    @Mapping(target = "merchantId", source = "storefront.merchantId")
    @Mapping(target = "sellerType", source = "sellerType")
    @Mapping(target = "merchantStatus", source = "merchantStatus")
    @Mapping(target = "salesChannelId", source = "storefront.salesChannelId")
    @Mapping(target = "salesChannelName", source = "salesChannelName")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "name", source = "storefront.name")
    @Mapping(target = "slug", source = "storefront.slug")
    @Mapping(target = "publicPath", source = "storefront.slug", qualifiedByName = "toPublicPath")
    @Mapping(target = "bio", source = "storefront.bio")
    @Mapping(target = "logoStorageKey", source = "storefront.logoStorageKey")
    @Mapping(target = "logoUrl", source = "storefront.logoUrl")
    @Mapping(target = "bannerStorageKey", source = "storefront.bannerStorageKey")
    @Mapping(target = "bannerUrl", source = "storefront.bannerUrl")
    @Mapping(target = "status", source = "storefront.status")
    @Mapping(target = "defaultStorefront", source = "storefront.defaultStorefront")
    @Mapping(target = "lifecycleReason", source = "storefront.lifecycleReason")
    @Mapping(target = "createdAt", source = "storefront.createdAt")
    @Mapping(target = "updatedAt", source = "storefront.updatedAt")
    @Mapping(target = "version", source = "storefront.version")
    public abstract StorefrontResponse toResponse(StorefrontOverviewResult result);

    @Named("toPublicPath")
    protected String toPublicPath(String slug) {
        if (slug == null || slug.isBlank()) {
            return null;
        }
        return "/s/" + slug;
    }
}
