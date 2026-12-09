package com.grab.service.sellerbff.internal.config;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.sse.SellerSseProperties;
import com.grab.service.sellerbff.internal.tracing.MdcCopyingTaskDecorator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(SellerSseProperties.class)
public class SellerSseConfig {

    @Bean("sseNotificationExecutor")
    public Executor sseNotificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(256);
        executor.setThreadNamePrefix("seller-sse-");
        MdcCopyingTaskDecorator taskDecorator = new MdcCopyingTaskDecorator();
        executor.setTaskDecorator(taskDecorator);
        executor.initialize();
        return executor;
    }
}
