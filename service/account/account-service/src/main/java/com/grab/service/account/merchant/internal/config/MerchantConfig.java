package com.grab.service.account.merchant.internal.config;

import com.grab.storage.adapter.s3.StorageInfraConfig;
import com.merchant.adapter.persistence.config.MerchantPersistenceConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import({
        MerchantUseCaseConfig.class,
        MerchantPersistenceConfig.class,
        MerchantModuleDataSourceConfig.class,
        MerchantModuleOutboxConfig.class,
        MerchantSecurityManifestPublicationConfig.class,
        StorageInfraConfig.class
})
public class MerchantConfig {
}
