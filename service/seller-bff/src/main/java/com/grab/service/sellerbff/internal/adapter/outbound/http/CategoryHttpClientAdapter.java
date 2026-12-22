package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.merchandising.catalog.CatalogCategoryHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CategoryTreeNodeHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.CategoryHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerCategoryOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class CategoryHttpClientAdapter implements SellerCategoryOutboundPort {

    private static final String SERVICE_NAME = "merchandising-service";

    private final WebClient merchandisingWebClient;
    private final WebClientExecutor executor;
    private final CategoryHttpClientMapper mapper;

    public CategoryHttpClientAdapter(
            @Qualifier("merchandisingWebClient") WebClient merchandisingWebClient,
            WebClientExecutor executor,
            CategoryHttpClientMapper mapper) {
        this.merchandisingWebClient = merchandisingWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public CategoryOutboundResult saveCategory(SaveCategoryRecord record) {
        CatalogCategoryHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/catalog/categories")
                        .bodyValue(mapper.toCreateRequest(record))
                        .retrieve()
                        .bodyToMono(CatalogCategoryHttpResponse.class));
        return mapper.toResult(response);
    }

    @Override
    public Optional<CategoryOutboundResult> findCategoryById(String categoryId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/catalog/categories/{categoryId}", categoryId)
                                .retrieve()
                                .bodyToMono(CatalogCategoryHttpResponse.class))
                .map(mapper::toResult);
    }

    @Override
    public CategoryNodeOutboundResult getCategoryTree(String rootId) {
        CategoryTreeNodeHttpResponse response = executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri(uriBuilder -> {
                                    var b = uriBuilder.path("/internal/v1/catalog/categories/tree");
                                    if (rootId != null && !rootId.isBlank()) {
                                        b.queryParam("rootCategoryId", rootId);
                                    }
                                    return b.build();
                                })
                                .retrieve()
                                .bodyToMono(CategoryTreeNodeHttpResponse.class))
                .orElse(null);
        return mapper.toTreeResult(response);
    }

    @Override
    public List<CategoryOutboundResult> findChildren(String categoryId) {
        List<CatalogCategoryHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri("/internal/v1/catalog/categories/{categoryId}/children", categoryId)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<CatalogCategoryHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toResultList(responses);
    }

    @Override
    public List<CategoryOutboundResult> findLeafCategories(String name, String listingRestriction) {
        List<CatalogCategoryHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            UriBuilder builder = uriBuilder
                                    .path("/internal/v1/catalog/categories/leaves");
                            if (name != null) {
                                builder.queryParam("name", name);
                            }
                            if (listingRestriction != null && !listingRestriction.isBlank()) {
                                builder.queryParam("listingRestriction", listingRestriction);
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<CatalogCategoryHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toResultList(responses);
    }

    @Override
    public void deleteCategory(String categoryId) {
        executor.run(SERVICE_NAME, () ->
                merchandisingWebClient.delete()
                        .uri("/internal/v1/catalog/categories/{categoryId}", categoryId)
                        .retrieve()
                        .bodyToMono(Void.class));
    }
}
