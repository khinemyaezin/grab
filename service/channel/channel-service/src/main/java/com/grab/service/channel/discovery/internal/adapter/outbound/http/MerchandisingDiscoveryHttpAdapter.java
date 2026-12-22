package com.grab.service.channel.discovery.internal.adapter.outbound.http;

import com.grab.discovery.application.port.outbound.CatalogPort;
import com.grab.discovery.application.port.outbound.InventoryPort;
import com.grab.discovery.application.port.outbound.PricingPort;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.channel.internal.adapter.outbound.http.ChannelWebClientExecutor;
import com.grab.service.contract.http.merchandising.catalog.ProductChannelPairHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductFactsHttpResponse.VariantFactsHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryAvailabilityHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.BatchQuoteHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.BatchQuoteHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceQuoteHttpResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class MerchandisingDiscoveryHttpAdapter implements CatalogPort, InventoryPort, PricingPort {

    private static final String SERVICE_NAME = "merchandising-service";

    private final WebClient merchandisingWebClient;
    private final ChannelWebClientExecutor executor;
    private final IdGenerator idGenerator;

    public MerchandisingDiscoveryHttpAdapter(
            @Qualifier("channelMerchandisingWebClient") WebClient merchandisingWebClient,
            ChannelWebClientExecutor executor,
            IdGenerator idGenerator) {
        this.merchandisingWebClient = merchandisingWebClient;
        this.executor = executor;
        this.idGenerator = idGenerator;
    }

    @Override
    public Optional<ProductFacts> findProduct(Id productId) {
        if (productId == null) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/catalog/discovery/products/{productId}", productId.getValue())
                                .retrieve()
                                .bodyToMono(ProductFactsHttpResponse.class))
                .map(result -> {
                    List<ProductOption> options = result.options() == null
                            ? List.of()
                            : result.options().stream()
                            .map(option -> new ProductOption(option.name(), option.values()))
                            .toList();
                    List<VariantFacts> variants = result.variants() == null
                            ? List.of()
                            : result.variants().stream().map(this::toVariant).toList();
                    return new ProductFacts(
                            toId(result.productId()),
                            toId(result.merchantId()),
                            toId(result.categoryId()),
                            result.title(),
                            result.slug(),
                            result.description(),
                            result.thumbnail(),
                            result.condition(),
                            result.conditionNote(),
                            result.status(),
                            options,
                            variants
                    );
                });
    }

    @Override
    public Optional<VariantFacts> findVariant(Id variantId) {
        if (variantId == null) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/catalog/discovery/variants/{variantId}/facts", variantId.getValue())
                                .retrieve()
                                .bodyToMono(VariantFactsHttpResponse.class))
                .map(this::toVariant);
    }

    @Override
    public List<ProductChannelPair> findPublishedProductChannelsAfter(Id productId, Id channelId, int limit) {
        List<ProductChannelPairHttpResponse> pairs = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var builder = uriBuilder
                                    .path("/internal/v1/catalog/discovery/publications/after")
                                    .queryParam("limit", limit);
                            if (productId != null) {
                                builder.queryParam("productId", productId.getValue());
                            }
                            if (channelId != null) {
                                builder.queryParam("salesChannelId", channelId.getValue());
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<ProductChannelPairHttpResponse>>() {}));
        return toProductChannelPairs(pairs);
    }

    @Override
    public List<ProductChannelPair> findPublishedProductChannelsBySku(String sku) {
        List<ProductChannelPairHttpResponse> pairs = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/catalog/discovery/publications/by-sku")
                                .queryParam("sku", sku)
                                .build())
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<ProductChannelPairHttpResponse>>() {}));
        return toProductChannelPairs(pairs);
    }

    @Override
    public List<ProductChannelPair> findPublishedProductChannelsForSalesChannelAfter(
            Id channelId, Id productId, int limit) {
        List<ProductChannelPairHttpResponse> pairs = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var builder = uriBuilder
                                    .path("/internal/v1/catalog/discovery/publications/by-sales-channel")
                                    .queryParam("salesChannelId", channelId.getValue())
                                    .queryParam("limit", limit);
                            if (productId != null) {
                                builder.queryParam("afterProductId", productId.getValue());
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<ProductChannelPairHttpResponse>>() {}));
        return toProductChannelPairs(pairs);
    }

    @Override
    public boolean isPublishedInChannel(Id productId, Id channelId) {
        if (productId == null || channelId == null) {
            return false;
        }
        Boolean published = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/catalog/discovery/products/{productId}/published")
                                .queryParam("salesChannelId", channelId.getValue())
                                .build(productId.getValue()))
                        .retrieve()
                        .bodyToMono(Boolean.class));
        return Boolean.TRUE.equals(published);
    }

    @Override
    public Availability available(String sku, Id merchantId, Id channelId) {
        InventoryAvailabilityHttpResponse stock = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri(uriBuilder -> {
                            var builder = uriBuilder
                                    .path("/internal/v1/inventory/availability/facts")
                                    .queryParam("sku", sku);
                            if (merchantId != null) {
                                builder.queryParam("merchantId", merchantId.getValue());
                            }
                            if (channelId != null) {
                                builder.queryParam("salesChannelId", channelId.getValue());
                            }
                            return builder.build();
                        })
                        .retrieve()
                        .bodyToMono(InventoryAvailabilityHttpResponse.class));
        return new Availability(stock.availableQty(), stock.allowBackorder());
    }

    @Override
    public List<String> skusAtLocation(Id locationId) {
        throw new IllegalStateException("Location SKU refresh requires a Merchandising location lookup contract");
    }

    @Override
    public Optional<QuotedPrice> quote(Id variantId, String currency, int quantity, Id channelId, Id regionId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri(uriBuilder -> {
                                    var builder = uriBuilder
                                            .path("/internal/v1/pricing/quotes")
                                            .queryParam("variantId", variantId.getValue())
                                            .queryParam("currencyCode", currency)
                                            .queryParam("quantity", quantity);
                                    if (channelId != null) {
                                        builder.queryParam("salesChannelId", channelId.getValue());
                                    }
                                    if (regionId != null) {
                                        builder.queryParam("regionId", regionId.getValue());
                                    }
                                    return builder.build();
                                })
                                .retrieve()
                                .bodyToMono(PriceQuoteHttpResponse.class))
                .map(this::toQuote);
    }

    @Override
    public Map<Id, QuotedPrice> quoteBatch(List<Id> variantIds, String currency, int quantity, Id channelId, Id regionId) {
        BatchQuoteHttpRequest request = new BatchQuoteHttpRequest(
                variantIds.stream().map(Id::getValue).toList(),
                currency,
                quantity,
                channelId != null ? channelId.getValue() : null,
                regionId != null ? regionId.getValue() : null
        );
        BatchQuoteHttpResponse batch = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/pricing/quotes/batch")
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(BatchQuoteHttpResponse.class));
        Map<Id, QuotedPrice> quotes = new LinkedHashMap<>();
        for (Id variantId : variantIds) {
            PriceQuoteHttpResponse quote = batch != null && batch.quotes() != null
                    ? batch.quotes().get(variantId.getValue())
                    : null;
            if (quote == null) {
                throw new IllegalStateException("Pricing batch response is missing a requested variant");
            }
            quotes.put(variantId, toQuote(quote));
        }
        return Map.copyOf(quotes);
    }

    private VariantFacts toVariant(VariantFactsHttpResponse result) {
        List<Id> channelIds = result.salesChannelIds() == null
                ? List.of()
                : result.salesChannelIds().stream().map(this::toId).toList();
        return new VariantFacts(
                toId(result.productId()),
                toId(result.variantId()),
                result.sku(),
                result.barcode(),
                result.title(),
                result.status(),
                result.manageInventory(),
                result.optionValues(),
                channelIds
        );
    }

    private List<ProductChannelPair> toProductChannelPairs(List<ProductChannelPairHttpResponse> pairs) {
        if (pairs == null || pairs.isEmpty()) {
            return Collections.emptyList();
        }
        return pairs.stream()
                .map(pair -> new ProductChannelPair(toId(pair.productId()), toId(pair.salesChannelId())))
                .toList();
    }

    private QuotedPrice toQuote(PriceQuoteHttpResponse quote) {
        return new QuotedPrice(quote.amount(), quote.originalAmount(), quote.currencyCode(), toId(quote.priceSetId()));
    }

    private Id toId(String raw) {
        return raw != null && !raw.isBlank() ? idGenerator.convertIdFrom(raw) : null;
    }
}
