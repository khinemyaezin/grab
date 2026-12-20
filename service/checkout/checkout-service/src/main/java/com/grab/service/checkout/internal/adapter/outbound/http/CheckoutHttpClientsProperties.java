package com.grab.service.checkout.internal.adapter.outbound.http;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "grab.http.clients")
public record CheckoutHttpClientsProperties(
        ClientProperties merchandising,
        ClientProperties channel
) {
    public CheckoutHttpClientsProperties {
        merchandising = merchandising != null
                ? merchandising
                : new ClientProperties("http://localhost:8082", Duration.ofSeconds(2), Duration.ofSeconds(5));
        channel = channel != null
                ? channel
                : new ClientProperties("http://localhost:8083", Duration.ofSeconds(2), Duration.ofSeconds(5));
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
