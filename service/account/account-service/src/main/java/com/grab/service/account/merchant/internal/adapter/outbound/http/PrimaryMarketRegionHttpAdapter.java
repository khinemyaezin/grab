package com.grab.service.account.merchant.internal.adapter.outbound.http;

import com.grab.service.account.internal.adapter.outbound.http.AccountWebClientExecutor;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.grab.service.contract.http.channel.region.RegionHttpResponse;
import com.merchant.application.port.outbound.PrimaryMarketRegionPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Locale;
import java.util.Optional;

@Component
public class PrimaryMarketRegionHttpAdapter implements PrimaryMarketRegionPort {

    private static final String SERVICE_NAME = "channel-service";

    private final WebClient channelWebClient;
    private final AccountWebClientExecutor executor;

    public PrimaryMarketRegionHttpAdapter(
            @Qualifier("accountChannelWebClient") WebClient channelWebClient,
            AccountWebClientExecutor executor) {
        this.channelWebClient = channelWebClient;
        this.executor = executor;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean hasActiveRegion(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return false;
        }
        String trimmed = countryCode.trim();
        String normalizedCountryCode = trimmed.toUpperCase(Locale.ROOT);
        Optional<RegionHttpResponse> region = executor.callOptional(SERVICE_NAME, () ->
                channelWebClient.get()
                        .uri("/internal/v1/regions/by-country/{countryCode}", normalizedCountryCode)
                        .retrieve()
                        .bodyToMono(RegionHttpResponse.class));
        return region.map(response -> "ACTIVE".equalsIgnoreCase(response.status())).orElse(false);
    }
}
