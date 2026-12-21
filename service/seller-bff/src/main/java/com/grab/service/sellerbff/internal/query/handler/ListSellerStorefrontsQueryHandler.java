package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListSellerStorefrontsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.StorefrontOverviewResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ChannelOutboundResult;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Component
public class ListSellerStorefrontsQueryHandler
        implements QueryHandler<ListSellerStorefrontsQuery, List<StorefrontOverviewResult>> {

    private static final Logger log = Loggers.getLogger(ListSellerStorefrontsQueryHandler.class);
    private static final int DEFAULT_CHANNEL_BATCH_SIZE = 50;

    private final SellerMerchantOutboundPort merchantOutboundPort;
    private final SellerSalesChannelOutboundPort salesChannelOutboundPort;

    public ListSellerStorefrontsQueryHandler(
            SellerMerchantOutboundPort merchantOutboundPort,
            SellerSalesChannelOutboundPort salesChannelOutboundPort
    ) {
        this.merchantOutboundPort = merchantOutboundPort;
        this.salesChannelOutboundPort = salesChannelOutboundPort;
    }

    @Override
    public List<StorefrontOverviewResult> handle(ListSellerStorefrontsQuery query) {
        String merchantId = query.merchantId();
        List<StorefrontOutboundResult> storefronts = merchantOutboundPort.listStorefronts(merchantId);
        if (storefronts == null || storefronts.isEmpty()) {
            return List.of();
        }
        Optional<MerchantOutboundResult> merchantOpt = findMerchantSafely(merchantId);
        String sellerType = merchantOpt.map(MerchantOutboundResult::businessType).orElse(null);
        String merchantStatus = merchantOpt.map(MerchantOutboundResult::status).orElse(null);
        Map<String, ChannelOutboundResult> channelsById = loadChannelsById(storefronts, merchantId);
        return storefronts.stream()
                .map(storefront -> {
                    ChannelOutboundResult channel = storefront.salesChannelId() == null
                            ? null
                            : channelsById.get(storefront.salesChannelId());
                    return new StorefrontOverviewResult(
                            storefront,
                            sellerType,
                            merchantStatus,
                            channel == null ? null : channel.name(),
                            channel == null ? null : channel.defaultCurrencyCode()
                    );
                })
                .toList();
    }

    private Map<String, ChannelOutboundResult> loadChannelsById(
            List<StorefrontOutboundResult> storefronts,
            String merchantId
    ) {
        List<String> neededChannelIds = storefronts.stream()
                .map(StorefrontOutboundResult::salesChannelId)
                .filter(Objects::nonNull)
                .filter(id -> !id.isBlank())
                .distinct()
                .toList();
        if (neededChannelIds.isEmpty()) {
            return Map.of();
        }
        Map<String, ChannelOutboundResult> channelsById = new HashMap<>();
        int pageSize = Math.max(neededChannelIds.size(), DEFAULT_CHANNEL_BATCH_SIZE);
        try {
            List<ChannelOutboundResult> channels = salesChannelOutboundPort.listChannels(merchantId, 0, pageSize);
            if (channels != null) {
                for (ChannelOutboundResult channel : channels) {
                    if (channel != null && channel.salesChannelId() != null) {
                        channelsById.put(channel.salesChannelId(), channel);
                    }
                }
            }
        } catch (RuntimeException exception) {
            log.warn("Failed to batch-load sales channels for storefront list merchantId={}", merchantId, exception);
        }
        for (String channelId : neededChannelIds) {
            if (!channelsById.containsKey(channelId)) {
                findChannelSafely(channelId, merchantId)
                        .ifPresent(channel -> channelsById.put(channelId, channel));
            }
        }
        return channelsById;
    }

    private Optional<MerchantOutboundResult> findMerchantSafely(String merchantId) {
        try {
            return merchantOutboundPort.findMerchantById(merchantId, null);
        } catch (RuntimeException exception) {
            log.debug("Skipped merchant summary enrichment for storefront list merchantId={}: {}",
                    merchantId, exception.getMessage());
            return Optional.empty();
        }
    }

    private Optional<ChannelOutboundResult> findChannelSafely(String salesChannelId, String merchantId) {
        try {
            return salesChannelOutboundPort.findChannelById(salesChannelId, merchantId);
        } catch (RuntimeException exception) {
            log.warn("Failed to enrich storefront list with sales channel salesChannelId={}", salesChannelId, exception);
            return Optional.empty();
        }
    }

    @Override
    public Class<ListSellerStorefrontsQuery> getQueryType() {
        return ListSellerStorefrontsQuery.class;
    }
}
