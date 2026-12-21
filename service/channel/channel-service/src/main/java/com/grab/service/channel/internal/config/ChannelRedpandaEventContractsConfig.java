package com.grab.service.channel.internal.config;

import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.security.core.SecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontBrandingUpdatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontStatusChangedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelDisabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelEnabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class ChannelRedpandaEventContractsConfig {

    public static final String SALES_CHANNEL_SECURITY_MANIFEST_DECLARED = "channel.saleschannel.security-manifest-declared";
    public static final String SALES_CHANNEL_CREATED = "channel.saleschannel.created";
    public static final String SALES_CHANNEL_ENABLED = "channel.saleschannel.enabled";
    public static final String SALES_CHANNEL_DISABLED = "channel.saleschannel.disabled";
    public static final String MERCHANT_APPROVED = "account.merchant.approved";
    public static final String STOREFRONT_CREATED = "account.merchant.storefront-created";
    public static final String STOREFRONT_BRANDING_UPDATED = "account.merchant.storefront-branding-updated";
    public static final String STOREFRONT_STATUS_CHANGED = "account.merchant.storefront-status-changed";
    public static final String WORKFLOW_TASK_DISPATCHED = "workflow.task.dispatched";
    public static final String WORKFLOW_TASK_OUTCOME = "workflow.task.outcome";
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
        RedpandaEventContract<SalesChannelCreatedIntegrationEvent> salesChannelCreated =
                RedpandaEventContract.of(
                        SALES_CHANNEL_CREATED,
                        SCHEMA_VERSION_V1,
                        SalesChannelCreatedIntegrationEvent.class,
                        SalesChannelCreatedIntegrationEvent::salesChannelId
                );
        RedpandaEventContract<SalesChannelEnabledIntegrationEvent> salesChannelEnabled =
                RedpandaEventContract.of(
                        SALES_CHANNEL_ENABLED,
                        SCHEMA_VERSION_V1,
                        SalesChannelEnabledIntegrationEvent.class,
                        SalesChannelEnabledIntegrationEvent::salesChannelId
                );
        RedpandaEventContract<SalesChannelDisabledIntegrationEvent> salesChannelDisabled =
                RedpandaEventContract.of(
                        SALES_CHANNEL_DISABLED,
                        SCHEMA_VERSION_V1,
                        SalesChannelDisabledIntegrationEvent.class,
                        SalesChannelDisabledIntegrationEvent::salesChannelId
                );
        RedpandaEventContract<MerchantApprovedIntegrationEvent> merchantApproved =
                RedpandaEventContract.of(
                        MERCHANT_APPROVED,
                        SCHEMA_VERSION_V1,
                        MerchantApprovedIntegrationEvent.class,
                        MerchantApprovedIntegrationEvent::merchantId
                );
        RedpandaEventContract<StorefrontCreatedIntegrationEvent> storefrontCreated =
                RedpandaEventContract.of(
                        STOREFRONT_CREATED,
                        SCHEMA_VERSION_V1,
                        StorefrontCreatedIntegrationEvent.class,
                        StorefrontCreatedIntegrationEvent::storefrontId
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
                salesChannelManifest,
                salesChannelCreated,
                salesChannelEnabled,
                salesChannelDisabled,
                merchantApproved,
                storefrontCreated,
                storefrontBrandingUpdated,
                storefrontStatusChanged,
                workflowTaskDispatched,
                workflowTaskOutcome
        );
        return () -> contracts;
    }
}
