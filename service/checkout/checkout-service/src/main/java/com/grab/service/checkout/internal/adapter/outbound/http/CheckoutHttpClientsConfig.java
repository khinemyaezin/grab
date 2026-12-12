package com.grab.service.checkout.internal.adapter.outbound.http;

import com.grab.authorization.infrastructure.transport.BearerTokenPropagationExchangeFilter;
import io.netty.channel.ChannelOption;
import org.slf4j.MDC;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CheckoutHttpClientsProperties.class)
public class CheckoutHttpClientsConfig {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String TRACE_HEADER = "X-Trace-Id";

    @Bean(name = "checkoutMerchandisingWebClient")
    public WebClient checkoutMerchandisingWebClient(
            WebClient.Builder builder,
            CheckoutHttpClientsProperties properties) {
        return createClient(builder, properties.merchandising());
    }

    @Bean(name = "checkoutChannelWebClient")
    public WebClient checkoutChannelWebClient(
            WebClient.Builder builder,
            CheckoutHttpClientsProperties properties) {
        return createClient(builder, properties.channel());
    }

    private WebClient createClient(WebClient.Builder builder, CheckoutHttpClientsProperties.ClientProperties config) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) config.connectTimeout().toMillis())
                .responseTimeout(config.readTimeout());

        return builder.clone()
                .baseUrl(config.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(traceIdPropagationFilter())
                .filter(BearerTokenPropagationExchangeFilter.propagateBearerToken())
                .build();
    }

    private ExchangeFilterFunction traceIdPropagationFilter() {
        return (request, next) -> {
            String traceId = MDC.get(TRACE_ID_KEY);
            if (traceId == null || traceId.isBlank()) {
                return next.exchange(request);
            }
            ClientRequest traced = ClientRequest.from(request)
                    .header(TRACE_HEADER, traceId)
                    .build();
            return next.exchange(traced);
        };
    }
}
