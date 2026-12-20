package com.grab.service.merchandising.internal.config.tracing;

import org.slf4j.MDC;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class MerchandisingTracingConfiguration {

    @Bean
    public FilterRegistrationBean<TraceIdFilter> traceIdFilter() {
        FilterRegistrationBean<TraceIdFilter> registration = new FilterRegistrationBean<>(new TraceIdFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.addUrlPatterns("/*");
        return registration;
    }

    @Bean
    public TaskDecorator merchandisingTaskDecorator() {
        return runnable -> {
            SecurityContext capturedContext = SecurityContextHolder.getContext();
            Map<String, String> capturedMdc = MDC.getCopyOfContextMap();
            Runnable mdcWrapped = () -> {
                Map<String, String> previous = MDC.getCopyOfContextMap();
                applyMdc(capturedMdc);
                try {
                    runnable.run();
                } finally {
                    applyMdc(previous);
                }
            };
            return DelegatingSecurityContextRunnable.create(mdcWrapped, capturedContext);
        };
    }

    private static void applyMdc(Map<String, String> context) {
        if (context == null || context.isEmpty()) {
            MDC.clear();
            return;
        }
        MDC.setContextMap(context);
    }
}
