package com.grab.service.sellerbff.internal.adapter.outbound.http;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "grab.http.clients")
public record SellerHttpClientsProperties(
        ClientProperties account,
        ClientProperties merchandising,
        ClientProperties channel,
        ClientProperties workflow
) {
    public SellerHttpClientsProperties {
        account = account != null ? account : new ClientProperties("http://localhost:8081", Duration.ofSeconds(2), Duration.ofSeconds(5));
        merchandising = merchandising != null ? merchandising : new ClientProperties("http://localhost:8082", Duration.ofSeconds(2), Duration.ofSeconds(5));
        channel = channel != null ? channel : new ClientProperties("http://localhost:8083", Duration.ofSeconds(2), Duration.ofSeconds(5));
        workflow = workflow != null ? workflow : new ClientProperties("http://localhost:8085", Duration.ofSeconds(2), Duration.ofSeconds(5));
    }

    public record ClientProperties(
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout
    ) {
        public ClientProperties {
            if (connectTimeout == null) {
                connectTimeout = Duration.ofSeconds(2);
            }
            if (readTimeout == null) {
                readTimeout = Duration.ofSeconds(5);
            }
        }
    }
}
