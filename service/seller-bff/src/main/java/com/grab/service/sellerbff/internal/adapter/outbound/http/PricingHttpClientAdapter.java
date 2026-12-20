package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.merchandising.pricing.CalculatedPriceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.ListVariantPriceSetLinksHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PriceListHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PricePreferenceHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.PriceSetHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.VariantPriceSetLinkHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.PricingHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class PricingHttpClientAdapter implements SellerPricingOutboundPort {

    private static final String SERVICE_NAME = "merchandising-service";

    private final WebClient merchandisingWebClient;
    private final WebClientExecutor executor;
    private final PricingHttpClientMapper mapper;

    public PricingHttpClientAdapter(
            @Qualifier("merchandisingWebClient") WebClient merchandisingWebClient,
            WebClientExecutor executor,
            PricingHttpClientMapper mapper) {
        this.merchandisingWebClient = merchandisingWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public PriceListOutboundResult createPriceList(CreatePriceListRecord record) {
        PriceListHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/pricing/price-lists")
                        .bodyValue(mapper.toCreatePriceListRequest(record))
                        .retrieve()
                        .bodyToMono(PriceListHttpResponse.class));
        return mapper.toPriceListResult(response);
    }

    @Override
    public Optional<PriceListOutboundResult> findPriceListById(String priceListId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/pricing/price-lists/{priceListId}", priceListId)
                                .retrieve()
                                .bodyToMono(PriceListHttpResponse.class))
                .map(mapper::toPriceListResult);
    }

    @Override
    public List<PriceListOutboundResult> listPriceLists() {
        List<PriceListHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.get()
                        .uri("/internal/v1/pricing/price-lists")
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<PriceListHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toPriceListResultList(responses);
    }

    @Override
    public PriceSetOutboundResult createPriceSet() {
        PriceSetHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/pricing/price-sets")
                        .retrieve()
                        .bodyToMono(PriceSetHttpResponse.class));
        return mapper.toPriceSetResult(response);
    }

    @Override
    public Optional<PriceSetOutboundResult> findPriceSetById(String priceSetId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/pricing/price-sets/{priceSetId}", priceSetId)
                                .retrieve()
                                .bodyToMono(PriceSetHttpResponse.class))
                .map(mapper::toPriceSetResult);
    }

    @Override
    public List<CalculatedPriceOutboundResult> calculatePrices(CalculatePriceRecord record) {
        List<CalculatedPriceHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/pricing/calculate")
                        .bodyValue(mapper.toCalculateRequest(record))
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<CalculatedPriceHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toCalculatedResultList(responses);
    }

    @Override
    public List<VariantPriceSetLinkOutboundResult> listVariantPriceLinks(List<String> variantIds) {
        List<String> safeIds = variantIds != null ? List.copyOf(variantIds) : List.of();
        ListVariantPriceSetLinksHttpRequest request = new ListVariantPriceSetLinksHttpRequest(safeIds);
        List<VariantPriceSetLinkHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/pricing/variant-price-links")
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<VariantPriceSetLinkHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toVariantPriceSetLinkList(responses);
    }

    @Override
    public PricePreferenceOutboundResult createPricePreference(CreatePricePreferenceRecord record) {
        PricePreferenceHttpResponse response = executor.call(SERVICE_NAME, () ->
                merchandisingWebClient.post()
                        .uri("/internal/v1/pricing/preferences")
                        .bodyValue(mapper.toCreatePreferenceRequest(record))
                        .retrieve()
                        .bodyToMono(PricePreferenceHttpResponse.class));
        return mapper.toPreferenceResult(response);
    }

    @Override
    public Optional<PricePreferenceOutboundResult> findPricePreference(String preferenceId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        merchandisingWebClient.get()
                                .uri("/internal/v1/pricing/preferences/{preferenceId}", preferenceId)
                                .retrieve()
                                .bodyToMono(PricePreferenceHttpResponse.class))
                .map(mapper::toPreferenceResult);
    }
}
