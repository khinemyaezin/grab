package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SellerCorsConfigTest {

    @Test
    void filtersWildcardOriginAndPreservesExplicitCorsConfiguration() {
        SellerCorsProperties properties = new SellerCorsProperties(
                List.of("*", "https://seller.grab.com", "http://localhost:5173"),
                List.of("GET", "POST"),
                List.of("Content-Type", "Authorization")
        );
        SellerCorsConfig config = new SellerCorsConfig();

        CorsConfigurationSource source = config.sellerCorsConfigurationSource(properties);
        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/merchants"));

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedOrigins()).containsExactly("https://seller.grab.com", "http://localhost:5173");
        assertThat(cors.getAllowedMethods()).containsExactly("GET", "POST");
        assertThat(cors.getAllowedHeaders()).containsExactly("Content-Type", "Authorization");
        assertThat(cors.getAllowCredentials()).isTrue();
    }

    @Test
    void handlesNullOriginListSafely() {
        SellerCorsProperties properties = new SellerCorsProperties(null, List.of("GET"), List.of());
        SellerCorsConfig config = new SellerCorsConfig();

        CorsConfigurationSource source = config.sellerCorsConfigurationSource(properties);
        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/merchants"));

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedOrigins()).isEmpty();
        assertThat(cors.getAllowCredentials()).isTrue();
    }
}
