package com.grab.service.authorizationserver.adapter.outbound.http;

import com.grab.service.authorizationserver.config.AuthorizationIssuerProperties;
import io.netty.channel.ChannelOption;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
public class AccountHttpClientConfig {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String TRACE_HEADER = "X-Trace-Id";

    @Bean(name = "authorizationAccountWebClient")
    public WebClient authorizationAccountWebClient(
            WebClient.Builder builder,
            AuthorizationIssuerProperties properties) {
        String baseUrl = properties.accountBaseUrl() != null && !properties.accountBaseUrl().isBlank()
                ? properties.accountBaseUrl()
                : "http://localhost:8081";
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, Math.max(100, properties.accountConnectTimeout()))
                .responseTimeout(Duration.ofMillis(Math.max(100, properties.accountReadTimeout())));

        return builder.clone()
                .baseUrl(baseUrl)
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
