package com.grab.service.merchandising.internal.config;

import com.grab.framework.security.SecurityManifestDeclaredIntegrationEvent;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class MerchandisingRedpandaEventContractsConfig {

    public static final String CATALOG_SECURITY_MANIFEST_DECLARED = "merchandising.catalog.security-manifest-declared";
    public static final String INVENTORY_SECURITY_MANIFEST_DECLARED = "merchandising.inventory.security-manifest-declared";
    public static final String INVENTORY_LOCATION_DISPLAY_CHANGED = "merchandising.inventory.location-display-changed";
    private static final int SCHEMA_VERSION_V1 = 1;

    @Bean
    public RedpandaEventContractContributor merchandisingRedpandaEventContractContributor() {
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
        RedpandaEventContract<LocationDisplayChangedIntegrationEvent> locationDisplayChanged =
                RedpandaEventContract.of(
                        INVENTORY_LOCATION_DISPLAY_CHANGED,
                        SCHEMA_VERSION_V1,
                        LocationDisplayChangedIntegrationEvent.class,
                        LocationDisplayChangedIntegrationEvent::locationId
                );
        List<RedpandaEventContract<?>> contracts = List.of(
                catalogManifest,
                inventoryManifest,
                locationDisplayChanged
        );
        return () -> contracts;
    }
}
