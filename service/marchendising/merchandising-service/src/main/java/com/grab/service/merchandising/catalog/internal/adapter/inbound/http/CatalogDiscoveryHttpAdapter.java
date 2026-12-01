package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.read.CatalogPublicationItem;
import com.catalog.application.model.read.CheckProductPublishedToChannelQuery;
import com.catalog.application.model.read.FindCatalogVariantSliceQuery;
import com.catalog.application.model.read.FindCatalogVariantSliceResult;
import com.catalog.application.model.read.FindPublishedVariantQuery;
import com.catalog.application.model.read.FindPublishedVariantResult;
import com.catalog.application.model.read.GetCatalogProductFactsQuery;
import com.catalog.application.model.read.GetCatalogProductFactsResult;
import com.catalog.application.model.read.GetCatalogVariantFactsQuery;
import com.catalog.application.model.read.ListCatalogPublicationsQuery;
import com.catalog.application.model.read.ListPublishedProductChannelsAfterQuery;
import com.catalog.application.model.read.ListPublishedProductChannelsAfterResult;
import com.catalog.application.model.read.ListPublishedProductChannelsBySkuQuery;
import com.catalog.application.model.read.ListPublishedProductChannelsForSalesChannelAfterQuery;
import com.catalog.application.model.read.ListVariantIdsForProductQuery;
import com.catalog.application.model.read.PublishedProductChannel;
import com.catalog.application.port.inbound.CheckProductPublishedToChannelUseCase;
import com.catalog.application.port.inbound.FindCatalogVariantSliceUseCase;
import com.catalog.application.port.inbound.FindPublishedVariantUseCase;
import com.catalog.application.port.inbound.ListCatalogPublicationsUseCase;
import com.catalog.application.port.inbound.ListPublishedProductChannelsAfterUseCase;
import com.catalog.application.port.inbound.ListPublishedProductChannelsBySkuUseCase;
import com.catalog.application.port.inbound.ListPublishedProductChannelsForSalesChannelAfterUseCase;
import com.catalog.application.port.inbound.ListVariantIdsForProductUseCase;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantSliceHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductChannelPairHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse.VariantFactsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.PublicationSliceHttpResponse;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.CatalogDiscoveryHttpMapper;
import com.grab.service.merchandising.catalog.internal.config.CatalogReadTransactional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
@CatalogReadTransactional
@RequestMapping("/internal/v1/catalog/discovery")
public class CatalogDiscoveryHttpAdapter {

    private final QueryBus queryBus;
    private final CheckProductPublishedToChannelUseCase checkProductPublishedToChannelUseCase;
    private final FindPublishedVariantUseCase findPublishedVariantUseCase;
    private final FindCatalogVariantSliceUseCase findCatalogVariantSliceUseCase;
    private final ListCatalogPublicationsUseCase listCatalogPublicationsUseCase;
    private final ListPublishedProductChannelsAfterUseCase listPublishedProductChannelsAfterUseCase;
    private final ListPublishedProductChannelsBySkuUseCase listPublishedProductChannelsBySkuUseCase;
    private final ListPublishedProductChannelsForSalesChannelAfterUseCase listPublishedProductChannelsForSalesChannelAfterUseCase;
    private final ListVariantIdsForProductUseCase listVariantIdsForProductUseCase;
    private final CatalogDiscoveryHttpMapper mapper;

    public CatalogDiscoveryHttpAdapter(
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            CheckProductPublishedToChannelUseCase checkProductPublishedToChannelUseCase,
            FindPublishedVariantUseCase findPublishedVariantUseCase,
            FindCatalogVariantSliceUseCase findCatalogVariantSliceUseCase,
            ListCatalogPublicationsUseCase listCatalogPublicationsUseCase,
            ListPublishedProductChannelsAfterUseCase listPublishedProductChannelsAfterUseCase,
            ListPublishedProductChannelsBySkuUseCase listPublishedProductChannelsBySkuUseCase,
            ListPublishedProductChannelsForSalesChannelAfterUseCase listPublishedProductChannelsForSalesChannelAfterUseCase,
            ListVariantIdsForProductUseCase listVariantIdsForProductUseCase,
            CatalogDiscoveryHttpMapper mapper) {
        this.queryBus = queryBus;
        this.checkProductPublishedToChannelUseCase = checkProductPublishedToChannelUseCase;
        this.findPublishedVariantUseCase = findPublishedVariantUseCase;
        this.findCatalogVariantSliceUseCase = findCatalogVariantSliceUseCase;
        this.listCatalogPublicationsUseCase = listCatalogPublicationsUseCase;
        this.listPublishedProductChannelsAfterUseCase = listPublishedProductChannelsAfterUseCase;
        this.listPublishedProductChannelsBySkuUseCase = listPublishedProductChannelsBySkuUseCase;
        this.listPublishedProductChannelsForSalesChannelAfterUseCase = listPublishedProductChannelsForSalesChannelAfterUseCase;
        this.listVariantIdsForProductUseCase = listVariantIdsForProductUseCase;
        this.mapper = mapper;
    }

    @GetMapping("/products/{productId}")
    public ResponseEntity<ProductFactsHttpResponse> findProductFacts(@PathVariable String productId) {
        if (productId == null || productId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetCatalogProductFactsQuery query = mapper.toProductFactsQuery(productId);
        GetCatalogProductFactsResult result = queryBus.dispatch(query);
        ProductFactsHttpResponse response = mapper.toProductFactsResponse(result);
        return response != null ? ResponseEntity.ok(response) : ResponseEntity.notFound().build();
    }

    @GetMapping("/variants/{variantId}/facts")
    public ResponseEntity<VariantFactsHttpResponse> findVariantFacts(@PathVariable String variantId) {
        if (variantId == null || variantId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetCatalogVariantFactsQuery query = mapper.toVariantFactsQuery(variantId);
        GetCatalogProductFactsResult result = queryBus.dispatch(query);
        VariantFactsHttpResponse response = mapper.toVariantFactsResponse(result, variantId);
        return response != null ? ResponseEntity.ok(response) : ResponseEntity.notFound().build();
    }

    @GetMapping("/products/{productId}/published")
    public ResponseEntity<Boolean> isPublishedInChannel(
            @PathVariable String productId,
            @RequestParam String salesChannelId) {
        if (productId == null || productId.isBlank() || salesChannelId == null || salesChannelId.isBlank()) {
            return ResponseEntity.ok(false);
        }
        boolean published = checkProductPublishedToChannelUseCase.execute(
                new CheckProductPublishedToChannelQuery(productId, salesChannelId));
        return ResponseEntity.ok(published);
    }

    @GetMapping("/variants/{variantId}/published")
    public ResponseEntity<CatalogVariantSliceHttpResponse> findPublishedVariantSlice(
            @PathVariable String variantId,
            @RequestParam String salesChannelId) {
        if (variantId == null || variantId.isBlank() || salesChannelId == null || salesChannelId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        FindPublishedVariantQuery query = mapper.toPublishedVariantQuery(variantId, salesChannelId);
        Optional<FindPublishedVariantResult> result = findPublishedVariantUseCase.execute(query);
        return result.map(mapper::toSliceResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/variants/{variantId}/slice")
    public ResponseEntity<CatalogVariantSliceHttpResponse> findVariant(@PathVariable String variantId) {
        if (variantId == null || variantId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        FindCatalogVariantSliceQuery query = mapper.toVariantSliceQuery(variantId);
        Optional<FindCatalogVariantSliceResult> result = findCatalogVariantSliceUseCase.execute(query);
        return result.map(mapper::toSliceResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/products/{productId}/variant-ids")
    public ResponseEntity<List<String>> variantIdsForProduct(@PathVariable String productId) {
        if (productId == null || productId.isBlank()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        List<String> ids = listVariantIdsForProductUseCase.execute(new ListVariantIdsForProductQuery(productId));
        return ResponseEntity.ok(ids != null ? ids : Collections.emptyList());
    }

    @GetMapping("/publications")
    public ResponseEntity<List<PublicationSliceHttpResponse>> listPublications() {
        ListCatalogPublicationsQuery query = mapper.toPublicationsQuery();
        List<CatalogPublicationItem> items = listCatalogPublicationsUseCase.execute(query);
        if (items == null || items.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(items.stream().map(mapper::toPublicationResponse).toList());
    }

    @GetMapping("/publications/after")
    public ResponseEntity<List<ProductChannelPairHttpResponse>> findPublishedProductChannelsAfter(
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String salesChannelId,
            @RequestParam(defaultValue = "100") int limit) {
        ListPublishedProductChannelsAfterQuery query = mapper.toChannelsAfterQuery(productId, salesChannelId, limit);
        ListPublishedProductChannelsAfterResult result = listPublishedProductChannelsAfterUseCase.execute(query);
        if (result == null || result.items() == null || result.items().isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(result.items().stream().map(mapper::toPairResponse).toList());
    }

    @GetMapping("/publications/by-sku")
    public ResponseEntity<List<ProductChannelPairHttpResponse>> findPublishedProductChannelsBySku(
            @RequestParam String sku) {
        if (sku == null || sku.isBlank()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        ListPublishedProductChannelsBySkuQuery query = mapper.toChannelsBySkuQuery(sku);
        List<PublishedProductChannel> items = listPublishedProductChannelsBySkuUseCase.execute(query);
        if (items == null || items.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(items.stream().map(mapper::toPairResponse).toList());
    }

    @GetMapping("/publications/by-sales-channel")
    public ResponseEntity<List<ProductChannelPairHttpResponse>> findPublishedProductChannelsForSalesChannelAfter(
            @RequestParam String salesChannelId,
            @RequestParam(required = false) String afterProductId,
            @RequestParam(defaultValue = "100") int limit) {
        if (salesChannelId == null || salesChannelId.isBlank()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        ListPublishedProductChannelsForSalesChannelAfterQuery query =
                mapper.toChannelsForSalesChannelQuery(salesChannelId, afterProductId, limit);
        List<PublishedProductChannel> items = listPublishedProductChannelsForSalesChannelAfterUseCase.execute(query);
        if (items == null || items.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(items.stream().map(mapper::toPairResponse).toList());
    }
}
