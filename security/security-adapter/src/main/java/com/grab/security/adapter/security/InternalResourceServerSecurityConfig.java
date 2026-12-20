package com.grab.security.adapter.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.BeanFactoryUtils;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.JwkSetUriJwtDecoderBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.util.ArrayList;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({SecurityFilterChain.class, JwtDecoder.class, BearerTokenAuthenticationFilter.class})
@Conditional(InternalResourceServerSecurityConfig.ResourceServerCondition.class)
public class InternalResourceServerSecurityConfig {

    @Bean
    @ConditionalOnMissingBean(JwtToActorAuthenticationConverter.class)
    public JwtToActorAuthenticationConverter jwtToActorAuthenticationConverter() {
        return new JwtToActorAuthenticationConverter();
    }

    @Bean
    @ConditionalOnMissingBean(name = "accessTokenJwtTypeCustomizer")
    public JwkSetUriJwtDecoderBuilderCustomizer accessTokenJwtTypeCustomizer() {
        JOSEObjectType accessTokenType = new JOSEObjectType("at+jwt");
        DefaultJOSEObjectTypeVerifier<SecurityContext> typeVerifier =
                new DefaultJOSEObjectTypeVerifier<>(accessTokenType, JOSEObjectType.JWT);
        return builder -> builder.jwtProcessorCustomizer(processor -> processor.setJWSTypeVerifier(typeVerifier));
    }

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain internalResourceServerFilterChain(
            HttpSecurity http,
            JwtToActorAuthenticationConverter jwtConverter,
            ObjectProvider<ObjectMapper> objectMapperProvider,
            ObjectProvider<InternalHttpPublicRoutes> publicRoutesProvider
    ) throws Exception {
        ObjectMapper configuredMapper = objectMapperProvider.getIfAvailable();
        ObjectMapper objectMapper = configuredMapper != null ? configuredMapper : createFallbackMapper();
        ProblemDetailSecurityErrorWriter errorWriter = new ProblemDetailSecurityErrorWriter(objectMapper);
        AuthenticationEntryPoint entryPoint = errorWriter.authenticationEntryPoint();
        AccessDeniedHandler deniedHandler = errorWriter.accessDeniedHandler();
        String[] publicPatterns = collectPublicPatterns(publicRoutesProvider);
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler))
                .authorizeHttpRequests(access -> {
                    access.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
                    if (publicPatterns.length > 0) {
                        access.requestMatchers(publicPatterns).permitAll();
                    }
                    access.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter)));
        return http.build();
    }

    private static String[] collectPublicPatterns(ObjectProvider<InternalHttpPublicRoutes> publicRoutesProvider) {
        List<String> collected = new ArrayList<>();
        publicRoutesProvider.orderedStream().forEach(routes -> {
            List<String> patterns = routes.patterns();
            for (String pattern : patterns) {
                if (pattern != null && !pattern.isBlank()) {
                    String trimmed = pattern.trim();
                    collected.add(trimmed);
                }
            }
        });
        return collected.toArray(new String[0]);
    }

    private static ObjectMapper createFallbackMapper() {
        return JsonMapper.builder().build();
    }

    static final class ResourceServerCondition extends SpringBootCondition {

        @Override
        public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
            Environment environment = context.getEnvironment();
            String jwkSetUri = environment.getProperty("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", "");
            if (!jwkSetUri.isBlank()) {
                return ConditionOutcome.match("Configured spring.security.oauth2.resourceserver.jwt.jwk-set-uri");
            }
            String issuerUri = environment.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri", "");
            if (!issuerUri.isBlank()) {
                return ConditionOutcome.match("Configured spring.security.oauth2.resourceserver.jwt.issuer-uri");
            }
            if (context.getBeanFactory() instanceof ListableBeanFactory beanFactory) {
                String[] decoders = BeanFactoryUtils.beanNamesForTypeIncludingAncestors(
                        beanFactory, JwtDecoder.class, true, false);
                if (decoders.length > 0) {
                    return ConditionOutcome.match("Found JwtDecoder bean");
                }
            }
            return ConditionOutcome.noMatch(
                    "Neither jwk-set-uri, issuer-uri, nor JwtDecoder bean is configured");
        }
    }
}
