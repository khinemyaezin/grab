package com.grab.service.channel.internal.config;

import com.grab.framework.security.SecurityManifestDeclaredIntegrationEvent;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class ChannelRedpandaEventContractsConfig {

    public static final String SALES_CHANNEL_SECURITY_MANIFEST_DECLARED = "channel.saleschannel.security-manifest-declared";
    private static final int SCHEMA_VERSION_V1 = 1;

    @Bean
    public RedpandaEventContractContributor channelRedpandaEventContractContributor() {
        RedpandaEventContract<SalesChannelSecurityManifestDeclaredIntegrationEvent> salesChannelManifest =
                RedpandaEventContract.of(
                        SALES_CHANNEL_SECURITY_MANIFEST_DECLARED,
                        SCHEMA_VERSION_V1,
                        SalesChannelSecurityManifestDeclaredIntegrationEvent.class,
                        SecurityManifestDeclaredIntegrationEvent::moduleKey
                );
        List<RedpandaEventContract<?>> contracts = List.of(salesChannelManifest);
        return () -> contracts;
    }
}
