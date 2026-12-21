package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetSellerStorefrontQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.StorefrontOverviewResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ChannelOutboundResult;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class GetSellerStorefrontQueryHandler
        implements QueryHandler<GetSellerStorefrontQuery, Optional<StorefrontOverviewResult>> {

    private static final Logger log = Loggers.getLogger(GetSellerStorefrontQueryHandler.class);

    private final SellerMerchantOutboundPort merchantOutboundPort;
    private final SellerSalesChannelOutboundPort salesChannelOutboundPort;

    public GetSellerStorefrontQueryHandler(
            SellerMerchantOutboundPort merchantOutboundPort,
            SellerSalesChannelOutboundPort salesChannelOutboundPort
    ) {
        this.merchantOutboundPort = merchantOutboundPort;
        this.salesChannelOutboundPort = salesChannelOutboundPort;
    }

    @Override
    public Optional<StorefrontOverviewResult> handle(GetSellerStorefrontQuery query) {
        return merchantOutboundPort.findStorefrontById(query.merchantId(), query.storefrontId())
                .map(storefront -> enrich(query.merchantId(), storefront));
    }

    private StorefrontOverviewResult enrich(String merchantId, StorefrontOutboundResult storefront) {
        Optional<MerchantOutboundResult> merchantOpt = findMerchantSafely(merchantId);
        Optional<ChannelOutboundResult> channelOpt = findChannelSafely(storefront.salesChannelId(), merchantId);
        return new StorefrontOverviewResult(
                storefront,
                merchantOpt.map(MerchantOutboundResult::businessType).orElse(null),
                merchantOpt.map(MerchantOutboundResult::status).orElse(null),
                channelOpt.map(ChannelOutboundResult::name).orElse(null),
                channelOpt.map(ChannelOutboundResult::defaultCurrencyCode).orElse(null)
        );
    }

    private Optional<MerchantOutboundResult> findMerchantSafely(String merchantId) {
        try {
            return merchantOutboundPort.findMerchantById(merchantId, null);
        } catch (RuntimeException exception) {
            log.debug("Skipped merchant summary enrichment for storefront merchantId={}: {}",
                    merchantId, exception.getMessage());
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
            log.warn("Failed to enrich storefront with sales channel salesChannelId={}", salesChannelId, exception);
            return Optional.empty();
        }
    }

    @Override
    public Class<GetSellerStorefrontQuery> getQueryType() {
        return GetSellerStorefrontQuery.class;
    }
}
