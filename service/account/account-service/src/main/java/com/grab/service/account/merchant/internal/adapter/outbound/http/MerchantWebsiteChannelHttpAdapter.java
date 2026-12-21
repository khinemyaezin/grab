package com.grab.service.account.merchant.internal.adapter.outbound.http;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.account.internal.adapter.outbound.http.AccountWebClientExecutor;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.merchant.application.port.outbound.MerchantWebsiteChannelLookupPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Optional;

@Component
public class MerchantWebsiteChannelHttpAdapter implements MerchantWebsiteChannelLookupPort {

    private static final String SERVICE_NAME = "channel-service";

    private final WebClient channelWebClient;
    private final AccountWebClientExecutor executor;
    private final IdGenerator idGenerator;

    public MerchantWebsiteChannelHttpAdapter(
            @Qualifier("accountChannelWebClient") WebClient channelWebClient,
            AccountWebClientExecutor executor,
            IdGenerator idGenerator
    ) {
        this.channelWebClient = channelWebClient;
        this.executor = executor;
        this.idGenerator = idGenerator;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<Id> findWebsiteChannelIdByMerchantId(Id merchantId) {
        if (merchantId == null) {
            return Optional.empty();
        }
        String merchantIdValue = merchantId.getValue();
        Optional<SalesChannelHttpResponse> responseOpt = executor.callOptional(SERVICE_NAME, () ->
                channelWebClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/sales-channels/website")
                                .queryParam("merchantId", merchantIdValue)
                                .build())
                        .retrieve()
                        .bodyToMono(SalesChannelHttpResponse.class));
        if (responseOpt.isEmpty()) {
            return Optional.empty();
        }
        SalesChannelHttpResponse response = responseOpt.get();
        String salesChannelId = response.salesChannelId();
        if (salesChannelId == null || salesChannelId.isBlank()) {
            return Optional.empty();
        }
        Id convertedId = idGenerator.convertIdFrom(salesChannelId);
        return Optional.of(convertedId);
    }
}
