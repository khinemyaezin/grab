package com.grab.service.account.internal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import({
        AccountDataSourceConfig.class,
        AccountBusConfig.class
})
public class AccountConfig {
}

