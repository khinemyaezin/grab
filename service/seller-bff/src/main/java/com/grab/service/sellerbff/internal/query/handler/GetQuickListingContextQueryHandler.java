package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.GetQuickListingContextQuery;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingContextResult;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.HomeDispatchOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ChannelOutboundResult;
import org.springframework.stereotype.Component;

import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Component
public class GetQuickListingContextQueryHandler
        implements QueryHandler<GetQuickListingContextQuery, QuickListingContextResult> {

    private static final String WEBSITE_CHANNEL_TYPE = "WEBSITE";
    private static final String STATUS_ENABLED = "ENABLED";
    private static final String READINESS_READY = "READY";
    private static final String READINESS_PROVISIONING = "PROVISIONING";

    private final SellerMerchantOutboundPort merchantOutboundPort;
    private final SellerSalesChannelOutboundPort salesChannelOutboundPort;
    private final SellerInventoryOutboundPort inventoryOutboundPort;

    public GetQuickListingContextQueryHandler(
            SellerMerchantOutboundPort merchantOutboundPort,
            SellerSalesChannelOutboundPort salesChannelOutboundPort,
            SellerInventoryOutboundPort inventoryOutboundPort
    ) {
        this.merchantOutboundPort = Objects.requireNonNull(merchantOutboundPort, "merchantOutboundPort");
        this.salesChannelOutboundPort = Objects.requireNonNull(salesChannelOutboundPort, "salesChannelOutboundPort");
        this.inventoryOutboundPort = Objects.requireNonNull(inventoryOutboundPort, "inventoryOutboundPort");
    }

    @Override
    public QuickListingContextResult handle(GetQuickListingContextQuery query) {
        String merchantId = query.merchantId();

        ChannelOutboundResult websiteChannel = findWebsiteChannel(merchantId).orElse(null);
        String channelId = websiteChannel != null ? websiteChannel.salesChannelId() : null;
        String currencyCode = websiteChannel != null ? websiteChannel.defaultCurrencyCode() : null;
        String defaultRegionName = websiteChannel != null ? websiteChannel.defaultRegionName() : null;
        boolean channelReady = websiteChannel != null
                && STATUS_ENABLED.equalsIgnoreCase(websiteChannel.status())
                && currencyCode != null
                && !currencyCode.isBlank();

        String storefrontSlug = resolveDefaultStorefrontSlug(merchantId);
        String publicStorePath = toPublicStorePath(storefrontSlug);
        boolean storefrontReady = publicStorePath != null;

        Optional<HomeDispatchOutboundResult> homeDispatchOpt =
                inventoryOutboundPort.getHomeDispatch(merchantId, channelId);
        HomeDispatchOutboundResult homeDispatch = homeDispatchOpt.orElse(null);
        String homeDispatchLocationId = homeDispatch != null ? homeDispatch.locationId() : null;
        boolean homeDispatchRouted = homeDispatch != null && homeDispatch.routedToWebsite();
        boolean dispatchReady = homeDispatch != null && homeDispatch.active() && homeDispatchRouted;

        boolean ready = channelReady && storefrontReady && dispatchReady;
        String readiness = ready ? READINESS_READY : READINESS_PROVISIONING;
        int currencyScale = resolveCurrencyScale(currencyCode);

        return new QuickListingContextResult(
                readiness,
                currencyCode,
                currencyScale,
                defaultRegionName,
                channelId,
                storefrontSlug,
                publicStorePath,
                homeDispatchLocationId,
                homeDispatchRouted
        );
    }

    @Override
    public Class<GetQuickListingContextQuery> getQueryType() {
        return GetQuickListingContextQuery.class;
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

    private static String toPublicStorePath(String storefrontSlug) {
        return storefrontSlug != null && !storefrontSlug.isBlank() ? "/s/" + storefrontSlug : null;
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
