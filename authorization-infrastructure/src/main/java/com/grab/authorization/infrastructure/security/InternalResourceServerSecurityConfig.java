package com.grab.authorization.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier;
import com.nimbusds.jose.proc.SecurityContext;
import jakarta.servlet.http.HttpServletResponse;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({SecurityFilterChain.class, JwtDecoder.class, BearerTokenAuthenticationFilter.class})
@Conditional(InternalResourceServerSecurityConfig.ResourceServerCondition.class)
public class InternalResourceServerSecurityConfig {

    private static final Logger log = Loggers.getLogger(InternalResourceServerSecurityConfig.class);
    private static final URI PROBLEM_TYPE = URI.create("urn:problem-type:internal-security-error");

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
            ObjectProvider<ObjectMapper> objectMapperProvider
    ) throws Exception {
        ObjectMapper configuredMapper = objectMapperProvider.getIfAvailable();
        ObjectMapper objectMapper = configuredMapper != null ? configuredMapper : createFallbackMapper();
        AuthenticationEntryPoint entryPoint = problemEntryPoint(objectMapper);
        AccessDeniedHandler deniedHandler = problemDeniedHandler(objectMapper);
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler))
                .authorizeHttpRequests(access -> access
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter)));
        return http.build();
    }

    private static AuthenticationEntryPoint problemEntryPoint(ObjectMapper objectMapper) {
        return (request, response, authException) -> {
            String requestUri = request.getRequestURI();
            String errorMessage = authException.getMessage();
            log.warn("Rejected unauthenticated internal request path={}: {}", requestUri, errorMessage);
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            writeProblem(
                    response,
                    objectMapper,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCategory.UNAUTHORIZED,
                    "sec.auth.unauthenticated",
                    "Authentication is required"
            );
        };
    }

    private static AccessDeniedHandler problemDeniedHandler(ObjectMapper objectMapper) {
        return (request, response, accessDeniedException) -> {
            String requestUri = request.getRequestURI();
            String errorMessage = accessDeniedException.getMessage();
            log.warn("Rejected unauthorized internal request path={}: {}", requestUri, errorMessage);
            writeProblem(
                    response,
                    objectMapper,
                    HttpStatus.FORBIDDEN,
                    ErrorCategory.FORBIDDEN,
                    "sec.access.denied",
                    "Access is denied"
            );
        };
    }

    private static void writeProblem(
            HttpServletResponse response,
            ObjectMapper objectMapper,
            HttpStatus status,
            ErrorCategory category,
            String code,
            String detail
    ) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        String categoryName = category.name();
        problem.setType(PROBLEM_TYPE);
        problem.setTitle(categoryName);
        problem.setProperty("code", code);
        problem.setProperty("category", categoryName);
        int statusCode = status.value();
        String utf8 = StandardCharsets.UTF_8.name();
        response.setStatus(statusCode);
        response.setCharacterEncoding(utf8);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        OutputStream outputStream = response.getOutputStream();
        objectMapper.writeValue(outputStream, problem);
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
