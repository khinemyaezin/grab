package com.grab.service.sellerbff.internal.adapter.outbound.http;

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
@EnableConfigurationProperties(SellerHttpClientsProperties.class)
public class SellerHttpClientsConfig {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String TRACE_HEADER = "X-Trace-Id";

    @Bean(name = "accountWebClient")
    public WebClient accountWebClient(WebClient.Builder builder, SellerHttpClientsProperties properties) {
        return createClient(builder, properties.account());
    }

    @Bean(name = "merchandisingWebClient")
    public WebClient merchandisingWebClient(WebClient.Builder builder, SellerHttpClientsProperties properties) {
        return createClient(builder, properties.merchandising());
    }

    @Bean(name = "channelWebClient")
    public WebClient channelWebClient(WebClient.Builder builder, SellerHttpClientsProperties properties) {
        return createClient(builder, properties.channel());
    }

    @Bean(name = "workflowWebClient")
    public WebClient workflowWebClient(WebClient.Builder builder, SellerHttpClientsProperties properties) {
        return createClient(builder, properties.workflow());
    }

    private WebClient createClient(WebClient.Builder builder, SellerHttpClientsProperties.ClientProperties config) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) config.connectTimeout().toMillis())
                .responseTimeout(config.readTimeout());

        return builder.clone()
                .baseUrl(config.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(traceIdPropagationFilter())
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
