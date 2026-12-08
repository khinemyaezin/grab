package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.VariationMatrixRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductSummaryResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariationMatrixResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GenerateVariationMatrixMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerProductBySlugMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerProductMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetSellerVariantMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SearchSellerProductsMapper;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.GenerateVariationMatrixQuery;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.GetSellerProductBySlugQuery;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.GetSellerProductQuery;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.GetSellerVariantQuery;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.SearchSellerProductsQuery;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductSummaryPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariationMatrixOutboundResult;
import com.grab.framework.cqrs.query.QueryBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SellerProductQueryService {

    private final QueryBus queryBus;
    private final GetSellerProductMapper getProductMapper;
    private final GetSellerProductBySlugMapper getProductBySlugMapper;
    private final SearchSellerProductsMapper searchProductsMapper;
    private final GetSellerVariantMapper getVariantMapper;
    private final GenerateVariationMatrixMapper generateVariationMatrixMapper;
    @Value("${grab.seller-oidc.issuer:}")
    private String oidcIssuer;

    public SellerProductQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetSellerProductMapper getProductMapper,
            GetSellerProductBySlugMapper getProductBySlugMapper,
            SearchSellerProductsMapper searchProductsMapper,
            GetSellerVariantMapper getVariantMapper,
            GenerateVariationMatrixMapper generateVariationMatrixMapper) {
        this.queryBus = queryBus;
        this.getProductMapper = getProductMapper;
        this.getProductBySlugMapper = getProductBySlugMapper;
        this.searchProductsMapper = searchProductsMapper;
        this.getVariantMapper = getVariantMapper;
        this.generateVariationMatrixMapper = generateVariationMatrixMapper;
    }

    public Optional<ProductResponse> getProduct(String merchantIdStr, String productIdStr) {
        GetSellerProductQuery query = getProductMapper.toQuery(merchantIdStr, productIdStr);
        Optional<ProductOutboundResult> result = queryBus.dispatch(query);
        return result.map(getProductMapper::toResponse);
    }

    public Optional<ProductResponse> getProductBySlug(String slug, SellerSecurityPrincipal principal) {
        GetSellerProductBySlugQuery query = getProductBySlugMapper.toQuery(slug);
        Optional<ProductOutboundResult> result = queryBus.dispatch(query);
        Optional<ProductResponse> product = result.map(getProductBySlugMapper::toResponse);
        if (principal != null && oidcIssuer.equals(principal.actor().issuer())) {
            String scope = principal.requiredScopeId();
            return product.flatMap(found -> getProduct(scope, found.id()));
        }
        return product;
    }

    public Page<ProductSummaryResponse> searchProducts(
            String merchantIdStr,
            String query,
            String variantStatus,
            String categoryId,
            String productStatus,
            int page,
            int size) {
        SearchSellerProductsQuery searchQuery = searchProductsMapper.toQuery(
                merchantIdStr, query, variantStatus, categoryId, productStatus, page, size);
        ProductSummaryPageOutboundResult results = queryBus.dispatch(searchQuery);
        List<ProductSummaryResponse> content = results != null && results.content() != null
                ? searchProductsMapper.toResponseList(results.content())
                : List.of();
        long totalElements = results != null ? results.totalElements() : content.size();
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        return new PageImpl<>(content, PageRequest.of(safePage, safeSize), totalElements);
    }

    public Optional<VariantResponse> getVariant(String merchantIdStr, String productIdStr, String variantIdStr) {
        GetSellerVariantQuery query = getVariantMapper.toQuery(merchantIdStr, productIdStr, variantIdStr);
        Optional<VariantOutboundResult> result = queryBus.dispatch(query);
        return result.map(getVariantMapper::toResponse);
    }

    public VariationMatrixResponse generateVariationMatrix(VariationMatrixRequest request) {
        GenerateVariationMatrixQuery query = generateVariationMatrixMapper.toQuery(request);
        VariationMatrixOutboundResult result = queryBus.dispatch(query);
        return generateVariationMatrixMapper.toResponse(result);
    }
}
