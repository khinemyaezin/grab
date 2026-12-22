package com.grab.service.account.internal.config;

import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.security.core.SecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantClosedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantReactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSuspendedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontActivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontBrandingUpdatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontDeactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontStatusChangedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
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
    public static final String MERCHANT_APPROVED = "account.merchant.approved";
    public static final String C2C_SELLER_APPROVED = "account.merchant.c2c-seller-approved";
    public static final String MERCHANT_SUSPENDED = "account.merchant.suspended";
    public static final String MERCHANT_REACTIVATED = "account.merchant.reactivated";
    public static final String MERCHANT_CLOSED = "account.merchant.closed";
    public static final String STOREFRONT_CREATED = "account.merchant.storefront-created";
    public static final String STOREFRONT_ACTIVATED = "account.merchant.storefront-activated";
    public static final String STOREFRONT_BRANDING_UPDATED = "account.merchant.storefront-branding-updated";
    public static final String STOREFRONT_STATUS_CHANGED = "account.merchant.storefront-status-changed";
    public static final String STOREFRONT_DEACTIVATED = "account.merchant.storefront-deactivated";
    public static final String CATALOG_SECURITY_MANIFEST_DECLARED = "merchandising.catalog.security-manifest-declared";
    public static final String INVENTORY_SECURITY_MANIFEST_DECLARED = "merchandising.inventory.security-manifest-declared";
    public static final String INVENTORY_LOCATION_DISPLAY_CHANGED = "merchandising.inventory.location-display-changed";
    public static final String SALES_CHANNEL_SECURITY_MANIFEST_DECLARED = "channel.saleschannel.security-manifest-declared";
    public static final String MERCHANT_WEBSITE_CHANNEL_CREATED = "channel.saleschannel.merchant-website-created";
    public static final String MERCHANT_WEBSITE_CHANNEL_ENABLED = "channel.saleschannel.merchant-website-enabled";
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
        RedpandaEventContract<MerchantApprovedIntegrationEvent> merchantApproved =
                RedpandaEventContract.of(
                        MERCHANT_APPROVED,
                        SCHEMA_VERSION_V1,
                        MerchantApprovedIntegrationEvent.class,
                        MerchantApprovedIntegrationEvent::merchantId
                );
        RedpandaEventContract<C2cSellerApprovedIntegrationEvent> c2cSellerApproved =
                RedpandaEventContract.of(
                        C2C_SELLER_APPROVED,
                        SCHEMA_VERSION_V1,
                        C2cSellerApprovedIntegrationEvent.class,
                        C2cSellerApprovedIntegrationEvent::merchantId
                );
        RedpandaEventContract<MerchantSuspendedIntegrationEvent> merchantSuspended =
                RedpandaEventContract.of(
                        MERCHANT_SUSPENDED,
                        SCHEMA_VERSION_V1,
                        MerchantSuspendedIntegrationEvent.class,
                        MerchantSuspendedIntegrationEvent::merchantId
                );
        RedpandaEventContract<MerchantReactivatedIntegrationEvent> merchantReactivated =
                RedpandaEventContract.of(
                        MERCHANT_REACTIVATED,
                        SCHEMA_VERSION_V1,
                        MerchantReactivatedIntegrationEvent.class,
                        MerchantReactivatedIntegrationEvent::merchantId
                );
        RedpandaEventContract<MerchantClosedIntegrationEvent> merchantClosed =
                RedpandaEventContract.of(
                        MERCHANT_CLOSED,
                        SCHEMA_VERSION_V1,
                        MerchantClosedIntegrationEvent.class,
                        MerchantClosedIntegrationEvent::merchantId
                );
        RedpandaEventContract<StorefrontCreatedIntegrationEvent> storefrontCreated =
                RedpandaEventContract.of(
                        STOREFRONT_CREATED,
                        SCHEMA_VERSION_V1,
                        StorefrontCreatedIntegrationEvent.class,
                        StorefrontCreatedIntegrationEvent::storefrontId
                );
        RedpandaEventContract<StorefrontActivatedIntegrationEvent> storefrontActivated =
                RedpandaEventContract.of(
                        STOREFRONT_ACTIVATED,
                        SCHEMA_VERSION_V1,
                        StorefrontActivatedIntegrationEvent.class,
                        StorefrontActivatedIntegrationEvent::storefrontId
                );
        RedpandaEventContract<StorefrontBrandingUpdatedIntegrationEvent> storefrontBrandingUpdated =
                RedpandaEventContract.of(
                        STOREFRONT_BRANDING_UPDATED,
                        SCHEMA_VERSION_V1,
                        StorefrontBrandingUpdatedIntegrationEvent.class,
                        StorefrontBrandingUpdatedIntegrationEvent::storefrontId
                );
        RedpandaEventContract<StorefrontStatusChangedIntegrationEvent> storefrontStatusChanged =
                RedpandaEventContract.of(
                        STOREFRONT_STATUS_CHANGED,
                        SCHEMA_VERSION_V1,
                        StorefrontStatusChangedIntegrationEvent.class,
                        StorefrontStatusChangedIntegrationEvent::storefrontId
                );
        RedpandaEventContract<StorefrontDeactivatedIntegrationEvent> storefrontDeactivated =
                RedpandaEventContract.of(
                        STOREFRONT_DEACTIVATED,
                        SCHEMA_VERSION_V1,
                        StorefrontDeactivatedIntegrationEvent.class,
                        StorefrontDeactivatedIntegrationEvent::storefrontId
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
        RedpandaEventContract<MerchantWebsiteChannelCreatedIntegrationEvent> merchantWebsiteChannelCreated =
                RedpandaEventContract.of(
                        MERCHANT_WEBSITE_CHANNEL_CREATED,
                        SCHEMA_VERSION_V1,
                        MerchantWebsiteChannelCreatedIntegrationEvent.class,
                        MerchantWebsiteChannelCreatedIntegrationEvent::merchantId
                );
        RedpandaEventContract<MerchantWebsiteChannelEnabledIntegrationEvent> merchantWebsiteChannelEnabled =
                RedpandaEventContract.of(
                        MERCHANT_WEBSITE_CHANNEL_ENABLED,
                        SCHEMA_VERSION_V1,
                        MerchantWebsiteChannelEnabledIntegrationEvent.class,
                        MerchantWebsiteChannelEnabledIntegrationEvent::merchantId
                );
        List<RedpandaEventContract<?>> contracts = List.of(
                identityManifest,
                merchantManifest,
                merchantApproved,
                c2cSellerApproved,
                merchantSuspended,
                merchantReactivated,
                merchantClosed,
                storefrontCreated,
                storefrontActivated,
                storefrontBrandingUpdated,
                storefrontStatusChanged,
                storefrontDeactivated,
                catalogManifest,
                inventoryManifest,
                inventoryLocationDisplay,
                salesChannelManifest,
                merchantWebsiteChannelCreated,
                merchantWebsiteChannelEnabled
        );
        return () -> contracts;
    }
}
