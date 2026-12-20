package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.framework.id.Id;
import com.grab.service.contract.http.channel.saleschannel.KeyResolutionHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.ProvisionChannelHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.PublishableKeyHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.SalesChannelHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class SalesChannelHttpClientAdapter implements SellerSalesChannelOutboundPort {

    private static final String SERVICE_NAME = "channel-service";

    private final WebClient channelWebClient;
    private final WebClientExecutor executor;
    private final SalesChannelHttpClientMapper mapper;

    public SalesChannelHttpClientAdapter(
            @Qualifier("channelWebClient") WebClient channelWebClient,
            WebClientExecutor executor,
            SalesChannelHttpClientMapper mapper) {
        this.channelWebClient = channelWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public ProvisionOutboundResult provisionMerchantWebsiteChannel(Id merchantId, String countryCode) {
        ProvisionChannelHttpResponse response = executor.call(SERVICE_NAME, () ->
                channelWebClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/sales-channels/provision-website")
                                .queryParam("merchantId", merchantId != null ? merchantId.getValue() : null)
                                .queryParam("countryCode", countryCode)
                                .build())
                        .retrieve()
                        .bodyToMono(ProvisionChannelHttpResponse.class));
        return mapper.toProvisionResult(response);
    }

    @Override
    public Optional<ChannelOutboundResult> findChannelById(String salesChannelId, String merchantId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        channelWebClient.get()
                                .uri(uriBuilder -> {
                                    var b = uriBuilder.path("/internal/v1/sales-channels/{salesChannelId}");
                                    if (merchantId != null && !merchantId.isBlank()) {
                                        b.queryParam("merchantId", merchantId);
                                    }
                                    return b.build(salesChannelId);
                                })
                                .retrieve()
                                .bodyToMono(SalesChannelHttpResponse.class))
                .map(mapper::toChannelResult);
    }

    @Override
    public List<ChannelOutboundResult> listChannels(String merchantId, int page, int size) {
        List<SalesChannelHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                channelWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/sales-channels")
                                    .queryParam("page", page)
                                    .queryParam("size", size);
                            if (merchantId != null && !merchantId.isBlank()) {
                                b.queryParam("merchantId", merchantId);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<SalesChannelHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toChannelResultList(responses);
    }

    @Override
    public PublishableKeyOutboundResult createPublishableKey(CreatePublishableKeyRecord record) {
        PublishableKeyHttpResponse response = executor.call(SERVICE_NAME, () ->
                channelWebClient.post()
                        .uri("/internal/v1/sales-channels/{salesChannelId}/keys",
                                record.salesChannelId() != null ? record.salesChannelId().getValue() : null)
                        .bodyValue(mapper.toCreateKeyRequest(record))
                        .retrieve()
                        .bodyToMono(PublishableKeyHttpResponse.class));
        return mapper.toPublishableKeyResult(response);
    }

    @Override
    public void revokePublishableKey(Id salesChannelId, Id keyId) {
        executor.run(SERVICE_NAME, () ->
                channelWebClient.delete()
                        .uri("/internal/v1/sales-channels/{salesChannelId}/keys/{keyId}",
                                salesChannelId != null ? salesChannelId.getValue() : null,
                                keyId != null ? keyId.getValue() : null)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public Optional<KeyResolutionOutboundResult> resolveKey(String rawToken) {
        return executor.callOptional(SERVICE_NAME, () ->
                        channelWebClient.get()
                                .uri(uriBuilder -> uriBuilder
                                        .path("/internal/v1/sales-channels/keys/resolve")
                                        .queryParam("rawToken", rawToken)
                                        .build())
                                .retrieve()
                                .bodyToMono(KeyResolutionHttpResponse.class))
                .map(mapper::toKeyResolutionResult);
    }
}
