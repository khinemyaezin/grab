package com.grab.service.authorizationserver.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.service.authorizationserver.adapter.inbound.web.AccountFormAuthenticationProvider;
import com.grab.service.authorizationserver.adapter.inbound.web.AuthorizationProtocolFailureHandler;
import com.grab.service.authorizationserver.adapter.inbound.web.ContextSelectionFilter;
import com.grab.service.authorizationserver.adapter.inbound.web.LiveIssuerSessionFilter;
import com.grab.service.authorizationserver.adapter.inbound.web.LoginRateLimitFilter;
import com.grab.service.authorizationserver.adapter.inbound.web.SelectedContextSessionStore;
import com.grab.service.authorizationserver.application.port.inbound.ResolveLiveIssuerSessionUseCase;
import com.grab.service.authorizationserver.core.grant.AuthorizationCodeRedeemProvider;
import com.grab.service.authorizationserver.core.grant.AuthorizationIdentity;
import com.grab.service.authorizationserver.core.grant.AuthorizationRefreshTokenProvider;
import com.grab.service.authorizationserver.core.introspection.AuthorizationTokenIntrospectionProvider;
import com.grab.service.authorizationserver.core.logout.ActiveClientLogoutProvider;
import com.grab.service.authorizationserver.core.logout.RotatedIdTokenAuthorizationService;
import com.grab.service.authorizationserver.core.revocation.AuthorizationTokenRevocationProvider;
import com.grab.service.authorizationserver.core.user.ContextAwareOAuth2AuthorizationService;
import com.grab.service.authorizationserver.core.user.ContextSelectionService;
import com.grab.service.authorizationserver.core.user.SelectedContextProvider;
import com.grab.service.authorizationserver.core.userinfo.AuthorizationUserInfoService;
import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.jackson2.SecurityJackson2Modules;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2Token;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationException;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationValidator;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2RefreshTokenAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.jackson2.OAuth2AuthorizationServerJackson2Module;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcLogoutAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.security.SpringSessionBackedSessionRegistry;

import java.net.URI;
import java.util.List;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
public class AuthorizationIssuerSecurityConfig {

    @Bean
    @Order(0)
    public SecurityFilterChain internalRevocationChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/internal/v1/oauth2/**")
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain issuerProtocol(HttpSecurity http,
                                              AuthorizationTokenIntrospectionProvider introspectionProvider,
                                              AuthorizationTokenRevocationProvider revocationProvider,
                                              AuthorizationUserInfoService userInfoService,
                                              ResolveLiveIssuerSessionUseCase liveSessionUseCase,
                                              ContextSelectionService contextService,
                                              SelectedContextSessionStore sessionStore,
                                              RequestCache requestCache,
                                              GrantFamilyStorePort store,
                                              OAuth2AuthorizationService authorizations,
                                              AuthorizationIdentity identities,
                                              RegisteredClientRepository clients,
                                              AuthorizationClientPolicies clientPolicies,
                                              MeterRegistry metrics,
                                              OAuth2TokenGenerator<? extends OAuth2Token> generator) throws Exception {
        OAuth2AuthorizationServerConfigurer issuer = OAuth2AuthorizationServerConfigurer.authorizationServer();
        AuthenticationFailureHandler failure = new AuthorizationProtocolFailureHandler();

        http.securityMatcher(issuer.getEndpointsMatcher())
                .with(issuer, endpoints -> endpoints
                        .tokenGenerator(generator)
                        .authorizationEndpoint(authorization -> authorization.authenticationProviders(providers ->
                                providers.forEach(provider -> {
                                    if (provider instanceof OAuth2AuthorizationCodeRequestAuthenticationProvider code) {
                                        code.setAuthenticationValidator(
                                                OAuth2AuthorizationCodeRequestAuthenticationValidator.DEFAULT_REDIRECT_URI_VALIDATOR
                                                        .andThen(OAuth2AuthorizationCodeRequestAuthenticationValidator.DEFAULT_SCOPE_VALIDATOR)
                                                        .andThen(context -> {
                                                            OAuth2AuthorizationCodeRequestAuthenticationToken token = context.getAuthentication();
                                                            String redirect = token.getRedirectUri();
                                                            if (!context.getRegisteredClient().getRedirectUris().contains(redirect)) {
                                                                OAuth2Error error = new OAuth2Error(OAuth2ErrorCodes.INVALID_REQUEST,
                                                                        "The redirect URI must exactly match the registration", null);
                                                                throw new OAuth2AuthorizationCodeRequestAuthenticationException(error, null);
                                                            }
                                                            Object method = token.getAdditionalParameters().get("code_challenge_method");
                                                            if (!"S256".equals(method)) {
                                                                OAuth2Error error = new OAuth2Error(OAuth2ErrorCodes.INVALID_REQUEST,
                                                                        "S256 PKCE is required", null);
                                                                throw new OAuth2AuthorizationCodeRequestAuthenticationException(error, null);
                                                            }
                                                        }));
                                    }
                                })))
                        .tokenEndpoint(token -> token
                                .authenticationProviders(providers -> {
                                    providers.replaceAll(provider -> {
                                        if (provider instanceof OAuth2AuthorizationCodeAuthenticationProvider) {
                                            return new AuthorizationCodeRedeemProvider(provider, authorizations, store, identities, clientPolicies);
                                        }
                                        if (provider instanceof OAuth2RefreshTokenAuthenticationProvider) {
                                            return new AuthorizationRefreshTokenProvider(provider, authorizations, store, identities, clientPolicies, metrics);
                                        }
                                        return provider;
                                    });
                                })
                                .errorResponseHandler(failure))
                        .tokenIntrospectionEndpoint(endpoint -> endpoint
                                .authenticationProviders(providers -> {
                                    providers.clear();
                                    providers.add(introspectionProvider);
                                })
                                .errorResponseHandler(failure))
                        .tokenRevocationEndpoint(endpoint -> endpoint
                                .authenticationProviders(providers -> {
                                    providers.clear();
                                    providers.add(revocationProvider);
                                })
                                .errorResponseHandler(failure))
                        .oidc(oidc -> oidc
                                .userInfoEndpoint(userInfo -> userInfo.userInfoMapper(userInfoService))
                                .logoutEndpoint(logout -> logout.authenticationProviders(providers -> providers.replaceAll(
                                        provider -> provider instanceof OidcLogoutAuthenticationProvider
                                                ? new ActiveClientLogoutProvider(provider, authorizations, clients) : provider)))))
                .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(requestCache))
                .exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/login"), htmlNavigationMatcher()))
                .addFilterAfter(new LiveIssuerSessionFilter(liveSessionUseCase), SecurityContextHolderFilter.class)
                .addFilterAfter(new ContextSelectionFilter(contextService, sessionStore, requestCache),
                        LiveIssuerSessionFilter.class);

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain issuerLogin(HttpSecurity http,
                                           AccountFormAuthenticationProvider formAuthProvider,
                                           StringRedisTemplate redis,
                                           AuthorizationIssuerProperties properties,
                                           RequestCache requestCache) throws Exception {
        RequestMatcher htmlNavigation = htmlNavigationMatcher();
        http.authenticationProvider(formAuthProvider)
                .requestCache(cache -> cache.requestCache(requestCache))
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"), htmlNavigation)
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), AnyRequestMatcher.INSTANCE))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(
                                "/login",
                                "/register",
                                "/error",
                                "/css/**",
                                "/images/**",
                                "/favicon.ico",
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .permitAll()
                        .failureHandler((request, response, exception) -> {
                            if (exception instanceof AuthenticationServiceException) {
                                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                            } else {
                                response.sendRedirect(request.getContextPath() + "/login?error");
                            }
                        }))
                .addFilterBefore(
                        new LoginRateLimitFilter(redis, properties.rateLimitMaxAttempts(), properties.rateLimitWindowSeconds()),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public AuthorizationServerSettings authorizationServerSettings(AuthorizationIssuerProperties properties,
                                                                    Environment environment) {
        String issuer = properties.issuer();
        boolean allowLoopback = environment.acceptsProfiles(Profiles.of("dev & !prod"));
        if (issuer == null || !AuthorizationClientPolicies.validUri(issuer, allowLoopback)) {
            throw new IllegalStateException("The issuer URL requires HTTPS or development loopback HTTP");
        }
        URI uri = URI.create(issuer);
        if (uri.getQuery() != null || issuer.endsWith("/")) {
            throw new IllegalStateException("The issuer URL must omit the query and trailing slash");
        }
        return AuthorizationServerSettings.builder().issuer(issuer).build();
    }

    @Bean
    public SessionRegistry sessionRegistry(FindByIndexNameSessionRepository<? extends Session> sessions) {
        return new SpringSessionBackedSessionRegistry<>(sessions);
    }

    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbc, AuthorizationClientPolicies policies) {
        JdbcRegisteredClientRepository persisted = new JdbcRegisteredClientRepository(jdbc);
        return new ActiveRegisteredClientRepository(persisted, policies);
    }

    @Bean
    public RequestCache authorizationRequestCache() {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        PathPatternRequestMatcher authorizeEndpoint = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.GET, "/oauth2/authorize");
        RequestMatcher htmlNavigation = htmlNavigationMatcher();
        RequestMatcher cacheableRequest = new AndRequestMatcher(authorizeEndpoint, htmlNavigation);
        requestCache.setRequestMatcher(cacheableRequest);
        return requestCache;
    }

    static RequestMatcher htmlNavigationMatcher() {
        MediaTypeRequestMatcher htmlAccept = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
        htmlAccept.setIgnoredMediaTypes(Set.of(MediaType.ALL));
        RequestMatcher navigateFetchMode = request -> {
            String fetchMode = request.getHeader("Sec-Fetch-Mode");
            return fetchMode == null || "navigate".equalsIgnoreCase(fetchMode);
        };
        return new AndRequestMatcher(htmlAccept, navigateFetchMode);
    }

    @Bean
    public OAuth2AuthorizationService authorizationService(JdbcTemplate jdbc,
                                                           SelectedContextProvider selectedContextProvider,
                                                           GrantFamilyStorePort grantFamilies) {
        RegisteredClientRepository clients = new JdbcRegisteredClientRepository(jdbc);
        JdbcOAuth2AuthorizationService authorizations = new JdbcOAuth2AuthorizationService(jdbc, clients);
        ObjectMapper json = new ObjectMapper();
        ClassLoader loader = AuthorizationIssuerSecurityConfig.class.getClassLoader();
        json.registerModules(SecurityJackson2Modules.getModules(loader));
        json.registerModule(new OAuth2AuthorizationServerJackson2Module());
        json.addMixIn(Long.class, AuthorizationLongMixin.class);
        List<String> legacyAudience = List.of("legacy");
        json.addMixIn(legacyAudience.getClass(), LegacyAudienceMixin.class);

        JdbcOAuth2AuthorizationService.OAuth2AuthorizationRowMapper rows =
                new JdbcOAuth2AuthorizationService.OAuth2AuthorizationRowMapper(clients);
        rows.setObjectMapper(json);
        authorizations.setAuthorizationRowMapper(rows);

        JdbcOAuth2AuthorizationService.OAuth2AuthorizationParametersMapper parameters =
                new JdbcOAuth2AuthorizationService.OAuth2AuthorizationParametersMapper();
        parameters.setObjectMapper(json);
        authorizations.setAuthorizationParametersMapper(parameters);

        OAuth2AuthorizationService contextAware =
                new ContextAwareOAuth2AuthorizationService(authorizations, selectedContextProvider);
        return new RotatedIdTokenAuthorizationService(contextAware, grantFamilies);
    }

    private interface AuthorizationLongMixin {}

    private interface LegacyAudienceMixin {}

    @Bean
    public OAuth2AuthorizationConsentService authorizationConsentService(JdbcTemplate jdbc, RegisteredClientRepository clients) {
        return new JdbcOAuth2AuthorizationConsentService(jdbc, clients);
    }
}
