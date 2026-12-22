package com.grab.service.merchandising.internal.config;

import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.security.core.SecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantClosedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantReactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSuspendedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductDeletedIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductPresentationChangedIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductPublishedToChannelIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductStatusChangedIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductUnpublishedFromChannelIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductVariantAddedIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductVariantDeletedIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductVariantRestoredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.ProductVariantUpdatedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventoryStatusChangedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationLinkedToChannelIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationStatusChangedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationUnlinkedFromChannelIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.StockAdjustedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.StockReceivedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.StockReservedIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.StockShippedIntegrationEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class MerchandisingRedpandaEventContractsConfig {

    public static final String CATALOG_SECURITY_MANIFEST_DECLARED = "merchandising.catalog.security-manifest-declared";
    public static final String INVENTORY_SECURITY_MANIFEST_DECLARED = "merchandising.inventory.security-manifest-declared";
    public static final String INVENTORY_LOCATION_DISPLAY_CHANGED = "merchandising.inventory.location-display-changed";
    public static final String INVENTORY_LOCATION_LINKED_TO_CHANNEL = "merchandising.inventory.location-linked-to-channel";
    public static final String INVENTORY_LOCATION_UNLINKED_FROM_CHANNEL = "merchandising.inventory.location-unlinked-from-channel";
    public static final String INVENTORY_LOCATION_STATUS_CHANGED = "merchandising.inventory.location-status-changed";
    public static final String INVENTORY_STOCK_ADJUSTED = "merchandising.inventory.stock-adjusted";
    public static final String INVENTORY_STOCK_RECEIVED = "merchandising.inventory.stock-received";
    public static final String INVENTORY_STOCK_RESERVED = "merchandising.inventory.stock-reserved";
    public static final String INVENTORY_STOCK_SHIPPED = "merchandising.inventory.stock-shipped";
    public static final String INVENTORY_STATUS_CHANGED = "merchandising.inventory.status-changed";
    public static final String CATALOG_PRODUCT_PUBLISHED = "merchandising.catalog.product-published-to-channel";
    public static final String CATALOG_PRODUCT_UNPUBLISHED = "merchandising.catalog.product-unpublished-from-channel";
    public static final String CATALOG_PRODUCT_PRESENTATION_CHANGED = "merchandising.catalog.product-presentation-changed";
    public static final String CATALOG_PRODUCT_STATUS_CHANGED = "merchandising.catalog.product-status-changed";
    public static final String CATALOG_PRODUCT_DELETED = "merchandising.catalog.product-deleted";
    public static final String CATALOG_VARIANT_ADDED = "merchandising.catalog.variant-added";
    public static final String CATALOG_VARIANT_UPDATED = "merchandising.catalog.variant-updated";
    public static final String CATALOG_VARIANT_DELETED = "merchandising.catalog.variant-deleted";
    public static final String CATALOG_VARIANT_RESTORED = "merchandising.catalog.variant-restored";
    public static final String MERCHANT_APPROVED = "account.merchant.approved";
    public static final String C2C_SELLER_APPROVED = "account.merchant.c2c-seller-approved";
    public static final String MERCHANT_SUSPENDED = "account.merchant.suspended";
    public static final String MERCHANT_REACTIVATED = "account.merchant.reactivated";
    public static final String MERCHANT_CLOSED = "account.merchant.closed";
    public static final String MERCHANT_WEBSITE_CHANNEL_CREATED = "channel.saleschannel.merchant-website-created";
    public static final String WORKFLOW_TASK_DISPATCHED = "workflow.task.dispatched";
    public static final String WORKFLOW_TASK_OUTCOME = "workflow.task.outcome";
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
        RedpandaEventContract<LocationLinkedToChannelIntegrationEvent> locationLinked =
                RedpandaEventContract.of(
                        INVENTORY_LOCATION_LINKED_TO_CHANNEL,
                        SCHEMA_VERSION_V1,
                        LocationLinkedToChannelIntegrationEvent.class,
                        LocationLinkedToChannelIntegrationEvent::locationId
                );
        RedpandaEventContract<LocationUnlinkedFromChannelIntegrationEvent> locationUnlinked =
                RedpandaEventContract.of(
                        INVENTORY_LOCATION_UNLINKED_FROM_CHANNEL,
                        SCHEMA_VERSION_V1,
                        LocationUnlinkedFromChannelIntegrationEvent.class,
                        LocationUnlinkedFromChannelIntegrationEvent::locationId
                );
        RedpandaEventContract<LocationStatusChangedIntegrationEvent> locationStatusChanged =
                RedpandaEventContract.of(
                        INVENTORY_LOCATION_STATUS_CHANGED,
                        SCHEMA_VERSION_V1,
                        LocationStatusChangedIntegrationEvent.class,
                        LocationStatusChangedIntegrationEvent::locationId
                );
        RedpandaEventContract<StockAdjustedIntegrationEvent> stockAdjusted =
                RedpandaEventContract.of(
                        INVENTORY_STOCK_ADJUSTED,
                        SCHEMA_VERSION_V1,
                        StockAdjustedIntegrationEvent.class,
                        StockAdjustedIntegrationEvent::inventoryItemId
                );
        RedpandaEventContract<StockReceivedIntegrationEvent> stockReceived =
                RedpandaEventContract.of(
                        INVENTORY_STOCK_RECEIVED,
                        SCHEMA_VERSION_V1,
                        StockReceivedIntegrationEvent.class,
                        StockReceivedIntegrationEvent::inventoryItemId
                );
        RedpandaEventContract<StockReservedIntegrationEvent> stockReserved =
                RedpandaEventContract.of(
                        INVENTORY_STOCK_RESERVED,
                        SCHEMA_VERSION_V1,
                        StockReservedIntegrationEvent.class,
                        StockReservedIntegrationEvent::inventoryItemId
                );
        RedpandaEventContract<StockShippedIntegrationEvent> stockShipped =
                RedpandaEventContract.of(
                        INVENTORY_STOCK_SHIPPED,
                        SCHEMA_VERSION_V1,
                        StockShippedIntegrationEvent.class,
                        StockShippedIntegrationEvent::inventoryItemId
                );
        RedpandaEventContract<InventoryStatusChangedIntegrationEvent> inventoryStatusChanged =
                RedpandaEventContract.of(
                        INVENTORY_STATUS_CHANGED,
                        SCHEMA_VERSION_V1,
                        InventoryStatusChangedIntegrationEvent.class,
                        InventoryStatusChangedIntegrationEvent::sku
                );
        RedpandaEventContract<ProductPublishedToChannelIntegrationEvent> productPublished =
                RedpandaEventContract.of(
                        CATALOG_PRODUCT_PUBLISHED,
                        SCHEMA_VERSION_V1,
                        ProductPublishedToChannelIntegrationEvent.class,
                        ProductPublishedToChannelIntegrationEvent::variantId
                );
        RedpandaEventContract<ProductUnpublishedFromChannelIntegrationEvent> productUnpublished =
                RedpandaEventContract.of(
                        CATALOG_PRODUCT_UNPUBLISHED,
                        SCHEMA_VERSION_V1,
                        ProductUnpublishedFromChannelIntegrationEvent.class,
                        ProductUnpublishedFromChannelIntegrationEvent::variantId
                );
        RedpandaEventContract<ProductPresentationChangedIntegrationEvent> productPresentationChanged =
                RedpandaEventContract.of(
                        CATALOG_PRODUCT_PRESENTATION_CHANGED,
                        SCHEMA_VERSION_V1,
                        ProductPresentationChangedIntegrationEvent.class,
                        ProductPresentationChangedIntegrationEvent::productId
                );
        RedpandaEventContract<ProductStatusChangedIntegrationEvent> productStatusChanged =
                RedpandaEventContract.of(
                        CATALOG_PRODUCT_STATUS_CHANGED,
                        SCHEMA_VERSION_V1,
                        ProductStatusChangedIntegrationEvent.class,
                        ProductStatusChangedIntegrationEvent::productId
                );
        RedpandaEventContract<ProductDeletedIntegrationEvent> productDeleted =
                RedpandaEventContract.of(
                        CATALOG_PRODUCT_DELETED,
                        SCHEMA_VERSION_V1,
                        ProductDeletedIntegrationEvent.class,
                        ProductDeletedIntegrationEvent::productId
                );
        RedpandaEventContract<ProductVariantAddedIntegrationEvent> variantAdded =
                RedpandaEventContract.of(
                        CATALOG_VARIANT_ADDED,
                        SCHEMA_VERSION_V1,
                        ProductVariantAddedIntegrationEvent.class,
                        ProductVariantAddedIntegrationEvent::productId
                );
        RedpandaEventContract<ProductVariantUpdatedIntegrationEvent> variantUpdated =
                RedpandaEventContract.of(
                        CATALOG_VARIANT_UPDATED,
                        SCHEMA_VERSION_V1,
                        ProductVariantUpdatedIntegrationEvent.class,
                        ProductVariantUpdatedIntegrationEvent::productId
                );
        RedpandaEventContract<ProductVariantDeletedIntegrationEvent> variantDeleted =
                RedpandaEventContract.of(
                        CATALOG_VARIANT_DELETED,
                        SCHEMA_VERSION_V1,
                        ProductVariantDeletedIntegrationEvent.class,
                        ProductVariantDeletedIntegrationEvent::productId
                );
        RedpandaEventContract<ProductVariantRestoredIntegrationEvent> variantRestored =
                RedpandaEventContract.of(
                        CATALOG_VARIANT_RESTORED,
                        SCHEMA_VERSION_V1,
                        ProductVariantRestoredIntegrationEvent.class,
                        ProductVariantRestoredIntegrationEvent::productId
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
        RedpandaEventContract<MerchantWebsiteChannelCreatedIntegrationEvent> merchantWebsiteChannelCreated =
                RedpandaEventContract.of(
                        MERCHANT_WEBSITE_CHANNEL_CREATED,
                        SCHEMA_VERSION_V1,
                        MerchantWebsiteChannelCreatedIntegrationEvent.class,
                        MerchantWebsiteChannelCreatedIntegrationEvent::merchantId
                );
        RedpandaEventContract<WorkflowTaskDispatchEvent> workflowTaskDispatched =
                RedpandaEventContract.of(
                        WORKFLOW_TASK_DISPATCHED,
                        SCHEMA_VERSION_V1,
                        WorkflowTaskDispatchEvent.class,
                        WorkflowTaskDispatchEvent::executionId
                );
        RedpandaEventContract<WorkflowTaskOutcomeEvent> workflowTaskOutcome =
                RedpandaEventContract.of(
                        WORKFLOW_TASK_OUTCOME,
                        SCHEMA_VERSION_V1,
                        WorkflowTaskOutcomeEvent.class,
                        WorkflowTaskOutcomeEvent::executionId
                );
        List<RedpandaEventContract<?>> contracts = List.of(
                catalogManifest,
                inventoryManifest,
                locationDisplayChanged,
                locationLinked,
                locationUnlinked,
                locationStatusChanged,
                stockAdjusted,
                stockReceived,
                stockReserved,
                stockShipped,
                inventoryStatusChanged,
                productPublished,
                productUnpublished,
                productPresentationChanged,
                productStatusChanged,
                productDeleted,
                variantAdded,
                variantUpdated,
                variantDeleted,
                variantRestored,
                merchantApproved,
                c2cSellerApproved,
                merchantSuspended,
                merchantReactivated,
                merchantClosed,
                merchantWebsiteChannelCreated,
                workflowTaskDispatched,
                workflowTaskOutcome
        );
        return () -> contracts;
    }
}
