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

import java.util.List;
import java.util.Optional;

@Component
public class ListSellerStorefrontsQueryHandler
        implements QueryHandler<ListSellerStorefrontsQuery, List<StorefrontOverviewResult>> {

    private static final Logger log = Loggers.getLogger(ListSellerStorefrontsQueryHandler.class);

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
        return storefronts.stream()
                .map(storefront -> {
                    Optional<ChannelOutboundResult> channelOpt =
                            findChannelSafely(storefront.salesChannelId(), merchantId);
                    return new StorefrontOverviewResult(
                            storefront,
                            sellerType,
                            merchantStatus,
                            channelOpt.map(ChannelOutboundResult::name).orElse(null),
                            channelOpt.map(ChannelOutboundResult::defaultCurrencyCode).orElse(null)
                    );
                })
                .toList();
    }

    private Optional<MerchantOutboundResult> findMerchantSafely(String merchantId) {
        try {
            return merchantOutboundPort.findMerchantById(merchantId, null);
        } catch (RuntimeException exception) {
            log.warn("Failed to enrich storefront list with merchant summary merchantId={}", merchantId, exception);
            return Optional.empty();
        }
    }

    private Optional<ChannelOutboundResult> findChannelSafely(String salesChannelId, String merchantId) {
        if (salesChannelId == null || salesChannelId.isBlank()) {
            return Optional.empty();
        }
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
