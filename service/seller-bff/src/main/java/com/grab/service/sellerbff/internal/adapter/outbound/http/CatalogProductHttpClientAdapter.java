package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.framework.id.Id;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariantOptionHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariantTypeHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.CatalogProductHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class CatalogProductHttpClientAdapter implements SellerProductCatalogOutboundPort {

    private static final String SERVICE_NAME = "merchandising-service";

    private final WebClient merchandisingWebClient;
    private final WebClientExecutor executor;
    private final CatalogProductHttpClientMapper mapper;

    public CatalogProductHttpClientAdapter(
            @Qualifier("merchandisingWebClient") WebClient merchandisingWebClient,
            WebClientExecutor executor,
            CatalogProductHttpClientMapper mapper) {
        this.merchandisingWebClient = merchandisingWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public ProductOutboundResult createProduct(CreateProductRecord record) {
        CatalogProductHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/catalog/products")
                        .bodyValue(mapper.toCreateRequest(record))
                        .retrieve()
                        .bodyToMono(CatalogProductHttpResponse.class));
        return mapper.toProductResult(response);
    }

    @Override
    public ProductOutboundResult updateProduct(Id merchantId, Id productId, UpdateProductRecord record) {
        CatalogProductHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.put()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/catalog/products/{productId}")
                                .queryParam("merchantId", merchantId != null ? merchantId.getValue() : null)
                                .build(productId != null ? productId.getValue() : null))
                        .bodyValue(mapper.toUpdateRequest(record))
                        .retrieve()
                        .bodyToMono(CatalogProductHttpResponse.class));
        return mapper.toProductResult(response);
    }

    @Override
    public void deleteProduct(Id merchantId, Id productId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.delete()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/catalog/products/{productId}")
                                .queryParam("merchantId", merchantId != null ? merchantId.getValue() : null)
                                .build(productId != null ? productId.getValue() : null))
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public ProductOutboundResult updateProductStatus(Id merchantId, Id productId, String status) {
        CatalogProductHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.patch()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/catalog/products/{productId}/status")
                                .queryParam("merchantId", merchantId != null ? merchantId.getValue() : null)
                                .queryParam("status", status)
                                .build(productId != null ? productId.getValue() : null))
                        .retrieve()
                        .bodyToMono(CatalogProductHttpResponse.class));
        return mapper.toProductResult(response);
    }

    @Override
    public Optional<ProductOutboundResult> findProductById(Id merchantId, Id productId) {
        if (merchantId == null || productId == null) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri(uriBuilder -> uriBuilder
                                        .path("/internal/v1/catalog/products/{productId}")
                                        .queryParam("merchantId", merchantId.getValue())
                                        .build(productId.getValue()))
                                .retrieve()
                                .bodyToMono(CatalogProductHttpResponse.class))
                .map(mapper::toProductResult);
    }

    @Override
    public Optional<ProductOutboundResult> findProductBySlug(String slug) {
        if (slug == null || slug.isBlank()) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/catalog/products/by-slug/{slug}", slug)
                                .retrieve()
                                .bodyToMono(CatalogProductHttpResponse.class))
                .map(mapper::toProductResult);
    }

    @Override
    public List<ProductSummaryOutboundResult> searchProducts(ProductSearchCriteriaRecord criteria) {
        List<ProductSummaryHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/catalog/products/search")
                                    .queryParam("page", criteria.page())
                                    .queryParam("size", criteria.size());
                            if (criteria.merchantId() != null) {
                                b.queryParam("merchantId", criteria.merchantId().getValue());
                            }
                            if (criteria.query() != null) {
                                b.queryParam("query", criteria.query());
                            }
                            if (criteria.variantStatus() != null) {
                                b.queryParam("variantStatus", criteria.variantStatus());
                            }
                            if (criteria.categoryId() != null) {
                                b.queryParam("categoryId", criteria.categoryId().getValue());
                            }
                            if (criteria.productStatus() != null) {
                                b.queryParam("productStatus", criteria.productStatus());
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<ProductSummaryHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toSummaryList(responses);
    }

    @Override
    public Optional<VariantOutboundResult> findVariantById(Id merchantId, Id productId, Id variantId) {
        if (merchantId == null || productId == null || variantId == null) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri(uriBuilder -> uriBuilder
                                        .path("/internal/v1/catalog/products/{productId}/variants/{variantId}")
                                        .queryParam("merchantId", merchantId.getValue())
                                        .build(productId.getValue(), variantId.getValue()))
                                .retrieve()
                                .bodyToMono(CatalogVariantHttpResponse.class))
                .map(mapper::toVariantResult);
    }

    @Override
    public List<VariantTypeOutboundResult> listVariantTypes(String name) {
        List<VariantTypeHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/catalog/variant-definitions/types");
                            if (name != null) {
                                b.queryParam("name", name);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<VariantTypeHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toVariantTypeList(responses);
    }

    @Override
    public List<VariantOptionOutboundResult> listVariantOptions(String name, String typeId) {
        List<VariantOptionHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/catalog/variant-definitions/options");
                            if (name != null) {
                                b.queryParam("name", name);
                            }
                            if (typeId != null && !typeId.isBlank()) {
                                b.queryParam("variantTypeId", typeId);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<VariantOptionHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toVariantOptionList(responses);
    }
}
