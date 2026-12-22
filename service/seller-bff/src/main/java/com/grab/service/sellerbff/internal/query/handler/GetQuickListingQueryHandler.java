package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.GetQuickListingQuery;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingDetailResult;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingMediaResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.HomeDispatchOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemPageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.SearchInventoryItemsRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.PriceEntryOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.PriceSetOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.VariantPriceSetLinkOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.DescriptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.MediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ChannelOutboundResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Component
public class GetQuickListingQueryHandler
        implements QueryHandler<GetQuickListingQuery, Optional<QuickListingDetailResult>> {

    private static final String VARIANT_ACTIVE = "ACTIVE";
    private static final String WEBSITE_CHANNEL_TYPE = "WEBSITE";

    private final SellerMerchantOutboundPort merchantOutboundPort;
    private final SellerSalesChannelOutboundPort salesChannelOutboundPort;
    private final SellerProductCatalogOutboundPort catalogOutboundPort;
    private final SellerPricingOutboundPort pricingOutboundPort;
    private final SellerInventoryOutboundPort inventoryOutboundPort;
    private final IdGenerator idGenerator;

    public GetQuickListingQueryHandler(
            SellerMerchantOutboundPort merchantOutboundPort,
            SellerSalesChannelOutboundPort salesChannelOutboundPort,
            SellerProductCatalogOutboundPort catalogOutboundPort,
            SellerPricingOutboundPort pricingOutboundPort,
            SellerInventoryOutboundPort inventoryOutboundPort,
            IdGenerator idGenerator
    ) {
        this.merchantOutboundPort = Objects.requireNonNull(merchantOutboundPort, "merchantOutboundPort");
        this.salesChannelOutboundPort = Objects.requireNonNull(salesChannelOutboundPort, "salesChannelOutboundPort");
        this.catalogOutboundPort = Objects.requireNonNull(catalogOutboundPort, "catalogOutboundPort");
        this.pricingOutboundPort = Objects.requireNonNull(pricingOutboundPort, "pricingOutboundPort");
        this.inventoryOutboundPort = Objects.requireNonNull(inventoryOutboundPort, "inventoryOutboundPort");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
    }

    @Override
    public Optional<QuickListingDetailResult> handle(GetQuickListingQuery query) {
        String merchantId = query.merchantId();
        Id merchantIdObj = idGenerator.convertIdFrom(merchantId);
        Id productIdObj = idGenerator.convertIdFrom(query.productId());
        Optional<ProductOutboundResult> productOpt = catalogOutboundPort.findProductById(merchantIdObj, productIdObj);
        if (productOpt.isEmpty()) {
            return Optional.empty();
        }
        ProductOutboundResult product = productOpt.get();
        List<VariantOutboundResult> activeVariants = activeVariants(product.variants());
        if (activeVariants.size() != 1) {
            return Optional.of(new QuickListingDetailResult(
                    false,
                    product.id(),
                    product.version(),
                    null,
                    0L,
                    null,
                    product.name(),
                    product.categoryId(),
                    product.categoryName(),
                    product.condition(),
                    product.conditionNote(),
                    null,
                    null,
                    null,
                    null,
                    2,
                    0,
                    null,
                    null,
                    null,
                    product.status(),
                    product.slug(),
                    null,
                    List.of()
            ));
        }
        VariantOutboundResult variant = activeVariants.getFirst();

        Optional<ChannelOutboundResult> websiteChannelOpt = findWebsiteChannel(merchantId);
        String channelId = websiteChannelOpt.map(ChannelOutboundResult::salesChannelId).orElse(null);
        String defaultCurrencyCode = websiteChannelOpt.map(ChannelOutboundResult::defaultCurrencyCode).orElse(null);

        PriceEntryOutboundResult basePrice = resolveBasePrice(variant.id(), defaultCurrencyCode);
        String resolvedCurrencyCode = basePrice != null && basePrice.currencyCode() != null
                ? basePrice.currencyCode()
                : defaultCurrencyCode;
        BigDecimal priceAmount = basePrice != null ? basePrice.amount() : null;
        int currencyScale = resolveCurrencyScale(resolvedCurrencyCode);

        Optional<HomeDispatchOutboundResult> homeDispatchOpt =
                inventoryOutboundPort.getHomeDispatch(merchantId, channelId);
        String homeDispatchLocationId = homeDispatchOpt.map(HomeDispatchOutboundResult::locationId).orElse(null);
        InventoryItemOutboundResult stockItem = findStockItem(merchantId, variant.sku(), variant.id(), homeDispatchLocationId);
        int quantity = stockItem != null ? stockItem.onHand() : 0;
        String inventoryItemId = stockItem != null ? stockItem.id() : null;

        String storefrontSlug = resolveDefaultStorefrontSlug(merchantId);
        String publicStorePath = storefrontSlug != null && !storefrontSlug.isBlank()
                ? "/s/" + storefrontSlug
                : null;

        String description = resolvePrimaryDescription(product.descriptions());
        List<QuickListingMediaResult> medias = toMediaResults(product.medias());
        String condition = product.condition() == null || product.condition().isBlank() ? "NEW" : product.condition();

        return Optional.of(new QuickListingDetailResult(
                true,
                product.id(),
                product.version(),
                variant.id(),
                variant.version(),
                variant.sku(),
                product.name(),
                product.categoryId(),
                product.categoryName(),
                condition,
                product.conditionNote(),
                description,
                variant.barcode(),
                priceAmount,
                resolvedCurrencyCode,
                currencyScale,
                quantity,
                inventoryItemId,
                homeDispatchLocationId,
                channelId,
                product.status(),
                product.slug(),
                publicStorePath,
                medias
        ));
    }

    @Override
    public Class<GetQuickListingQuery> getQueryType() {
        return GetQuickListingQuery.class;
    }

    private Optional<ChannelOutboundResult> findWebsiteChannel(String merchantId) {
        List<ChannelOutboundResult> channels = salesChannelOutboundPort.listChannels(merchantId, 0, 20);
        if (channels == null) {
            return Optional.empty();
        }
        return channels.stream()
                .filter(channel -> WEBSITE_CHANNEL_TYPE.equalsIgnoreCase(channel.type()))
                .findFirst();
    }

    private String resolveDefaultStorefrontSlug(String merchantId) {
        List<StorefrontOutboundResult> storefronts = merchantOutboundPort.listStorefronts(merchantId);
        if (storefronts == null || storefronts.isEmpty()) {
            return null;
        }
        return storefronts.stream()
                .filter(StorefrontOutboundResult::defaultStorefront)
                .map(StorefrontOutboundResult::slug)
                .findFirst()
                .orElse(storefronts.getFirst().slug());
    }

    private List<VariantOutboundResult> activeVariants(List<VariantOutboundResult> variants) {
        if (variants == null) {
            return List.of();
        }
        return variants.stream()
                .filter(variant -> variant.status() == null || VARIANT_ACTIVE.equalsIgnoreCase(variant.status()))
                .toList();
    }

    private PriceEntryOutboundResult resolveBasePrice(String variantId, String preferredCurrency) {
        if (variantId == null || variantId.isBlank()) {
            return null;
        }
        List<VariantPriceSetLinkOutboundResult> links = pricingOutboundPort.listVariantPriceLinks(List.of(variantId));
        if (links == null || links.isEmpty()) {
            return null;
        }
        String priceSetId = links.getFirst().priceSetId();
        Optional<PriceSetOutboundResult> priceSetOpt = pricingOutboundPort.findPriceSetById(priceSetId);
        if (priceSetOpt.isEmpty() || priceSetOpt.get().prices() == null || priceSetOpt.get().prices().isEmpty()) {
            return null;
        }
        List<PriceEntryOutboundResult> prices = priceSetOpt.get().prices();
        if (preferredCurrency != null && !preferredCurrency.isBlank()) {
            Optional<PriceEntryOutboundResult> matched = prices.stream()
                    .filter(entry -> preferredCurrency.equalsIgnoreCase(entry.currencyCode())
                            && (entry.priceListId() == null || entry.priceListId().isBlank()))
                    .findFirst();
            if (matched.isPresent()) {
                return matched.get();
            }
        }
        return prices.stream()
                .filter(entry -> entry.priceListId() == null || entry.priceListId().isBlank())
                .findFirst()
                .orElse(prices.getFirst());
    }

    private InventoryItemOutboundResult findStockItem(
            String merchantId,
            String sku,
            String variantId,
            String locationId
    ) {
        if (locationId == null || locationId.isBlank()) {
            return null;
        }
        SearchInventoryItemsRecord criteria = new SearchInventoryItemsRecord(
                merchantId,
                sku,
                locationId,
                null,
                variantId,
                0,
                10
        );
        InventoryItemPageOutboundResult page = inventoryOutboundPort.searchItems(criteria);
        if (page == null || page.content() == null || page.content().isEmpty()) {
            return null;
        }
        return page.content().getFirst();
    }

    private static String resolvePrimaryDescription(List<DescriptionOutboundResult> descriptions) {
        if (descriptions == null || descriptions.isEmpty()) {
            return "";
        }
        return descriptions.stream()
                .filter(desc -> "default".equalsIgnoreCase(desc.name()))
                .map(DescriptionOutboundResult::description)
                .findFirst()
                .orElse(descriptions.getFirst().description());
    }

    private static List<QuickListingMediaResult> toMediaResults(List<MediaOutboundResult> medias) {
        if (medias == null || medias.isEmpty()) {
            return List.of();
        }
        return medias.stream()
                .map(media -> new QuickListingMediaResult(
                        media.id(),
                        media.storageKey(),
                        media.url(),
                        media.contentType(),
                        media.rank()
                ))
                .toList();
    }

    private static int resolveCurrencyScale(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return 2;
        }
        try {
            int digits = Currency.getInstance(currencyCode.trim().toUpperCase(Locale.ROOT)).getDefaultFractionDigits();
            return Math.max(digits, 0);
        } catch (IllegalArgumentException ignored) {
            return 2;
        }
    }
}
