package com.grab.service.sellerbff.internal.tracing;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

@Configuration(proxyBeanMethods = false)
public class TracingConfiguration {

    @Bean
    public FilterRegistrationBean<TraceIdFilter> traceIdFilter() {
        TraceIdFilter filter = new TraceIdFilter();
        FilterRegistrationBean<TraceIdFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.addUrlPatterns("/*");
        return registration;
    }

    @Bean
    public TaskDecorator mdcCopyingTaskDecorator() {
        TaskDecorator mdcDecorator = new MdcCopyingTaskDecorator();
        return runnable -> {
            SecurityContext capturedContext = SecurityContextHolder.getContext();
            Runnable mdcWrapped = mdcDecorator.decorate(runnable);
            return DelegatingSecurityContextRunnable.create(mdcWrapped, capturedContext);
        };
    }

    @Bean
    public ScheduledTraceContextAspect scheduledTraceContextAspect() {
        return new ScheduledTraceContextAspect();
    }
}
