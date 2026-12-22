package com.grab.service.checkout.cart.internal.adapter.outbound.http;

import com.cart.application.port.outbound.CatalogBuyabilityPort;
import com.cart.application.port.outbound.InventoryAvailabilityPort;
import com.cart.application.port.outbound.PricingQuotePort;
import com.cart.application.port.outbound.SalesChannelLookupPort;
import com.cart.domain.exception.CartDomainError;
import com.cart.domain.exception.CartDomainException;
import com.grab.framework.exception.DownstreamServiceException;
import com.grab.framework.exception.RemoteDomainException;
import com.grab.service.checkout.internal.adapter.outbound.http.CheckoutWebClientExecutor;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelSliceHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantSliceHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.InventoryAvailabilityHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceQuoteHttpResponse;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Optional;

/** One instance per cart command, so stock is queried for the merchant of the validated variant. */
public final class CartPeerHttpQueries
        implements SalesChannelLookupPort, CatalogBuyabilityPort, PricingQuotePort, InventoryAvailabilityPort {

    private static final String CHANNEL_SERVICE = "channel-service";
    private static final String MERCHANDISING_SERVICE = "merchandising-service";

    private final WebClient channelWebClient;
    private final WebClient merchandisingWebClient;
    private final CheckoutWebClientExecutor executor;
    private final int quantity;
    private final String regionId;
    private BuyableVariant variant;

    public CartPeerHttpQueries(
            WebClient channelWebClient,
            WebClient merchandisingWebClient,
            CheckoutWebClientExecutor executor,
            int quantity,
            String regionId) {
        this.channelWebClient = channelWebClient;
        this.merchandisingWebClient = merchandisingWebClient;
        this.executor = executor;
        this.quantity = quantity;
        this.regionId = regionId;
    }

    @Override
    public Optional<ChannelSnapshot> findEnabled(String salesChannelId) {
        try {
            Optional<SalesChannelSliceHttpResponse> channel = executor.callOptional(CHANNEL_SERVICE, () ->
                    channelWebClient.get()
                            .uri("/internal/v1/sales-channels/{salesChannelId}/context/slice", salesChannelId)
                            .retrieve()
                            .bodyToMono(SalesChannelSliceHttpResponse.class));
            return channel
                    .filter(slice -> "ENABLED".equalsIgnoreCase(slice.status()))
                    .map(slice -> new ChannelSnapshot(slice.salesChannelId(), slice.channelType()));
        } catch (DownstreamServiceException | RemoteDomainException | IllegalArgumentException exception) {
            var error = new CartDomainError.ChannelDisabled(salesChannelId);
            throw peerFailure(error, "Sales channel lookup unavailable", exception);
        }
    }

    @Override
    public Optional<BuyableVariant> findPublished(String variantId, String salesChannelId) {
        try {
            Optional<CatalogVariantSliceHttpResponse> result = executor.callOptional(MERCHANDISING_SERVICE, () ->
                    merchandisingWebClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path("/internal/v1/catalog/discovery/variants/{variantId}/published")
                                    .queryParam("salesChannelId", salesChannelId)
                                    .build(variantId))
                            .retrieve()
                            .bodyToMono(CatalogVariantSliceHttpResponse.class));
            Optional<CatalogVariantSliceHttpResponse> active = result
                    .filter(slice -> "ACTIVE".equalsIgnoreCase(slice.productStatus()));
            if (active.isEmpty()) {
                return Optional.empty();
            }
            CatalogVariantSliceHttpResponse slice = active.get();
            variant = new BuyableVariant(
                    slice.variantId(),
                    slice.productId(),
                    slice.merchantId(),
                    slice.sku(),
                    slice.barcode(),
                    slice.title(),
                    slice.itemCondition(),
                    slice.conditionNote(),
                    slice.untracked()
            );
            return Optional.of(variant);
        } catch (DownstreamServiceException | RemoteDomainException | IllegalArgumentException exception) {
            var error = new CartDomainError.NotPublished(variantId, salesChannelId);
            throw peerFailure(error, "Catalog lookup unavailable", exception);
        }
    }

    @Override
    public Optional<QuotedUnitPrice> quote(String variantId, String currency, int total, String salesChannelId) {
        try {
            Optional<PriceQuoteHttpResponse> quote = executor.callOptional(MERCHANDISING_SERVICE, () ->
                    merchandisingWebClient.get()
                            .uri(uriBuilder -> {
                                var builder = uriBuilder
                                        .path("/internal/v1/pricing/quotes")
                                        .queryParam("variantId", variantId)
                                        .queryParam("currencyCode", currency)
                                        .queryParam("quantity", total);
                                if (salesChannelId != null && !salesChannelId.isBlank()) {
                                    builder.queryParam("salesChannelId", salesChannelId);
                                }
                                if (regionId != null && !regionId.isBlank()) {
                                    builder.queryParam("regionId", regionId);
                                }
                                return builder.build();
                            })
                            .retrieve()
                            .bodyToMono(PriceQuoteHttpResponse.class));
            return quote.map(result -> new QuotedUnitPrice(result.amount(), result.currencyCode()));
        } catch (DownstreamServiceException | RemoteDomainException | IllegalArgumentException exception) {
            var error = new CartDomainError.NotPriced(variantId);
            throw peerFailure(error, "Pricing quote unavailable", exception);
        }
    }

    @Override
    public Availability available(String sku, String salesChannelId) {
        if (variant.untracked()) {
            return new Availability(0, true);
        }
        try {
            Optional<InventoryAvailabilityHttpResponse> stock = executor.callOptional(MERCHANDISING_SERVICE, () ->
                    merchandisingWebClient.get()
                            .uri(uriBuilder -> {
                                var builder = uriBuilder
                                        .path("/internal/v1/inventory/availability/facts")
                                        .queryParam("sku", sku);
                                if (variant.sellerId() != null && !variant.sellerId().isBlank()) {
                                    builder.queryParam("merchantId", variant.sellerId());
                                }
                                if (salesChannelId != null && !salesChannelId.isBlank()) {
                                    builder.queryParam("salesChannelId", salesChannelId);
                                }
                                return builder.build();
                            })
                            .retrieve()
                            .bodyToMono(InventoryAvailabilityHttpResponse.class));
            InventoryAvailabilityHttpResponse resolved = stock.orElseThrow(
                    () -> new IllegalStateException("Inventory returned no stock result"));
            return new Availability(resolved.availableQty(), false);
        } catch (DownstreamServiceException | RemoteDomainException | IllegalArgumentException | IllegalStateException exception) {
            var error = new CartDomainError.InsufficientStock(sku, quantity, 0);
            throw peerFailure(error, "Inventory availability lookup unavailable", exception);
        }
    }

    private CartDomainException peerFailure(CartDomainError error, String message, Exception cause) {
        var exception = new CartDomainException(error, message);
        exception.initCause(cause);
        return exception;
    }
}
