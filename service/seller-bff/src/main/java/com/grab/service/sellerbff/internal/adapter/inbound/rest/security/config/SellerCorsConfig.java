package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SellerCorsProperties.class)
public class SellerCorsConfig {

    @Bean
    public CorsConfigurationSource sellerCorsConfigurationSource(SellerCorsProperties corsProperties) {
        CorsConfiguration cors = new CorsConfiguration();
        List<String> configuredOrigins = corsProperties.cors() == null ? List.of() : corsProperties.cors();
        List<String> allowedOrigins = configuredOrigins.stream()
                .filter(origin -> !"*".equals(origin))
                .toList();
        cors.setAllowedOrigins(allowedOrigins);
        cors.setAllowedMethods(corsProperties.corsAllowedMethods());
        cors.setAllowedHeaders(corsProperties.corsAllowedHeaders());
        cors.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
