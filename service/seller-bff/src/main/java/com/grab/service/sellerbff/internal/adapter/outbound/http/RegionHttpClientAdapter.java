package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.channel.region.RegionHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.RegionHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerRegionOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class RegionHttpClientAdapter implements SellerRegionOutboundPort {

    private static final String SERVICE_NAME = "channel-service";

    private final WebClient channelWebClient;
    private final WebClientExecutor executor;
    private final RegionHttpClientMapper mapper;

    public RegionHttpClientAdapter(
            @Qualifier("channelWebClient") WebClient channelWebClient,
            WebClientExecutor executor,
            RegionHttpClientMapper mapper) {
        this.channelWebClient = channelWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public Optional<RegionOutboundResult> findRegionById(String regionId) {
        if (regionId == null || regionId.isBlank()) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        channelWebClient.get()
                                .uri("/internal/v1/regions/{regionId}", regionId)
                                .retrieve()
                                .bodyToMono(RegionHttpResponse.class))
                .map(mapper::toResult);
    }

    @Override
    public Optional<RegionOutboundResult> findRegionByCountryCode(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        channelWebClient.get()
                                .uri("/internal/v1/regions/by-country/{countryCode}", countryCode)
                                .retrieve()
                                .bodyToMono(RegionHttpResponse.class))
                .map(mapper::toResult);
    }

    @Override
    public List<String> listSupportedCountryCodes() {
        List<String> codes = executor.call(SERVICE_NAME, () ->
                channelWebClient.get()
                        .uri("/internal/v1/regions/supported-countries")
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<String>>() {}));
        return codes == null ? Collections.emptyList() : codes;
    }
}
