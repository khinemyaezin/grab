package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config.SellerModuleSecurityConfigurer;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SellerOidcSecurityConfig {

    @Bean
    SecurityFilterChain sellerOidcSecurity(
            HttpSecurity http,
            List<SellerModuleSecurityConfigurer> modules,
            DefaultOAuth2AuthorizationRequestResolver requests,
            AuthorizationRequestRepository<OAuth2AuthorizationRequest> authorizationRequests,
            OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> codeClient,
            OAuth2AuthorizedClientRepository clients,
            SellerOidcUserService oidcUserService,
            SellerOidcLoginSuccessHandler loginSuccessHandler,
            SellerOidcLoginFailureHandler loginFailureHandler,
            SellerScopeSessionIndexer scopeSessionIndexer,
            AuthenticationEntryPoint entryPoint,
            AccessDeniedHandler deniedHandler,
            CorsConfigurationSource sellerCorsConfigurationSource
    ) throws Exception {
        SellerScopeSessionIndexingFilter scopeSessionIndexingFilter =
                new SellerScopeSessionIndexingFilter(scopeSessionIndexer);
        PathPatternRequestMatcher.Builder matchers = PathPatternRequestMatcher.withDefaults();
        PathPatternRequestMatcher sellerApi = matchers.matcher("/api/v1/**");
        http.cors(configuration -> configuration.configurationSource(sellerCorsConfigurationSource))
                .exceptionHandling(errors ->
                        errors.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
                .authorizeHttpRequests(access -> {
                    access.requestMatchers(
                                    "/actuator/health",
                                    "/actuator/health/**",
                                    SellerOidcRoutes.LOGIN,
                                    SellerOidcRoutes.CALLBACK,
                                    "/swagger-ui/**",
                                    "/v3/api-docs/**")
                            .permitAll();
                    modules.forEach(module -> module.configure(access));
                    access.requestMatchers(sellerApi).denyAll()
                            .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                            .anyRequest().authenticated();
                })
                .logout(AbstractHttpConfigurer::disable)
                .oauth2Login(login -> login.authorizedClientRepository(clients)
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(requests)
                                .authorizationRequestRepository(authorizationRequests))
                        .tokenEndpoint(endpoint -> endpoint.accessTokenResponseClient(codeClient))
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                        .successHandler(loginSuccessHandler)
                        .failureHandler(loginFailureHandler))
                .addFilterAfter(scopeSessionIndexingFilter, AnonymousAuthenticationFilter.class);

        return http.build();
    }
}
