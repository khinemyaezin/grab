package com.grab.service.account.internal.config;

import com.grab.framework.security.SecurityManifestDeclaredIntegrationEvent;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class AccountRedpandaEventContractsConfig {

    public static final String IDENTITY_SECURITY_MANIFEST_DECLARED = "account.identity.security-manifest-declared";
    public static final String MERCHANT_SECURITY_MANIFEST_DECLARED = "account.merchant.security-manifest-declared";
    public static final String CATALOG_SECURITY_MANIFEST_DECLARED = "merchandising.catalog.security-manifest-declared";
    public static final String INVENTORY_SECURITY_MANIFEST_DECLARED = "merchandising.inventory.security-manifest-declared";
    public static final String INVENTORY_LOCATION_DISPLAY_CHANGED = "merchandising.inventory.location-display-changed";
    public static final String SALES_CHANNEL_SECURITY_MANIFEST_DECLARED = "channel.saleschannel.security-manifest-declared";
    private static final int SCHEMA_VERSION_V1 = 1;

    @Bean
    public RedpandaEventContractContributor accountRedpandaEventContractContributor() {
        RedpandaEventContract<IdentitySecurityManifestDeclaredIntegrationEvent> identityManifest =
                RedpandaEventContract.of(
                        IDENTITY_SECURITY_MANIFEST_DECLARED,
                        SCHEMA_VERSION_V1,
                        IdentitySecurityManifestDeclaredIntegrationEvent.class,
                        SecurityManifestDeclaredIntegrationEvent::moduleKey
                );
        RedpandaEventContract<MerchantSecurityManifestDeclaredIntegrationEvent> merchantManifest =
                RedpandaEventContract.of(
                        MERCHANT_SECURITY_MANIFEST_DECLARED,
                        SCHEMA_VERSION_V1,
                        MerchantSecurityManifestDeclaredIntegrationEvent.class,
                        SecurityManifestDeclaredIntegrationEvent::moduleKey
                );
        RedpandaEventContract<CatalogSecurityManifestDeclaredIntegrationEvent> catalogManifest =
                RedpandaEventContract.of(
                        CATALOG_SECURITY_MANIFEST_DECLARED,
                        SCHEMA_VERSION_V1,
                        CatalogSecurityManifestDeclaredIntegrationEvent.class,
                        SecurityManifestDeclaredIntegrationEvent::moduleKey
                );
        RedpandaEventContract<InventorySecurityManifestDeclaredIntegrationEvent> inventoryManifest =
                RedpandaEventContract.of(
                        INVENTORY_SECURITY_MANIFEST_DECLARED,
                        SCHEMA_VERSION_V1,
                        InventorySecurityManifestDeclaredIntegrationEvent.class,
                        SecurityManifestDeclaredIntegrationEvent::moduleKey
                );
        RedpandaEventContract<LocationDisplayChangedIntegrationEvent> inventoryLocationDisplay =
                RedpandaEventContract.of(
                        INVENTORY_LOCATION_DISPLAY_CHANGED,
                        SCHEMA_VERSION_V1,
                        LocationDisplayChangedIntegrationEvent.class,
                        LocationDisplayChangedIntegrationEvent::locationId
                );
        RedpandaEventContract<SalesChannelSecurityManifestDeclaredIntegrationEvent> salesChannelManifest =
                RedpandaEventContract.of(
                        SALES_CHANNEL_SECURITY_MANIFEST_DECLARED,
                        SCHEMA_VERSION_V1,
                        SalesChannelSecurityManifestDeclaredIntegrationEvent.class,
                        SecurityManifestDeclaredIntegrationEvent::moduleKey
                );
        List<RedpandaEventContract<?>> contracts = List.of(
                identityManifest,
                merchantManifest,
                catalogManifest,
                inventoryManifest,
                inventoryLocationDisplay,
                salesChannelManifest
        );
        return () -> contracts;
    }
}
