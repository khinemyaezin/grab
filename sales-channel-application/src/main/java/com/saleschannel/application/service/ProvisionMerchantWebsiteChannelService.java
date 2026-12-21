package com.saleschannel.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.saleschannel.application.exception.SalesChannelServiceError;
import com.saleschannel.application.exception.SalesChannelServiceException;
import com.saleschannel.application.model.write.ProvisionMerchantWebsiteChannelCommand;
import com.saleschannel.application.model.write.ProvisionSalesChannelResult;
import com.saleschannel.application.port.inbound.ProvisionMerchantWebsiteChannelUseCase;
import com.saleschannel.application.port.outbound.PrimaryMarketRegionPort;
import com.saleschannel.domain.aggregate.SalesChannel;
import com.saleschannel.domain.policy.MerchantWebsiteChannelPolicy;
import com.saleschannel.domain.port.outbound.SalesChannelRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public class ProvisionMerchantWebsiteChannelService implements ProvisionMerchantWebsiteChannelUseCase {
    private static final String WEBSITE_NAME = "Website";

    private final SalesChannelRepository salesChannels;
    private final IdGenerator idGenerator;
    private final PrimaryMarketRegionPort primaryMarketRegionPort;
    private final MerchantWebsiteChannelPolicy websiteChannelPolicy;

    public ProvisionMerchantWebsiteChannelService(
            SalesChannelRepository salesChannels,
            IdGenerator idGenerator,
            PrimaryMarketRegionPort primaryMarketRegionPort,
            MerchantWebsiteChannelPolicy websiteChannelPolicy
    ) {
        this.salesChannels = salesChannels;
        this.idGenerator = idGenerator;
        this.primaryMarketRegionPort = primaryMarketRegionPort;
        this.websiteChannelPolicy = websiteChannelPolicy;
    }

    @Override
    public ProvisionSalesChannelResult execute(ProvisionMerchantWebsiteChannelCommand command) {
        Id merchantId = Objects.requireNonNull(command.merchantId(), "merchantId is required");
        if (!websiteChannelPolicy.supportsAutomaticProvisioning(command.merchantType())) {
            return new ProvisionSalesChannelResult(null, false);
        }
        Optional<SalesChannel> existing = salesChannels.findWebsiteByMerchantId(merchantId);
        return existing.map(this::existingChannelResult).orElseGet(() -> createWebsite(command));
    }

    private ProvisionSalesChannelResult existingChannelResult(SalesChannel channel) {
        Id channelId = channel.getId();
        return new ProvisionSalesChannelResult(channelId, false);
    }

    private ProvisionSalesChannelResult createWebsite(ProvisionMerchantWebsiteChannelCommand command) {
        Instant now = Instant.now();
        Id newChannelId = idGenerator.generateId();
        Id merchantId = command.merchantId();
        SalesChannel channel = SalesChannel.createWebsite(
                newChannelId,
                merchantId,
                WEBSITE_NAME,
                now
        );
        String countryCode = command.primaryMarketCountryCode();
        Optional<Id> regionOpt = primaryMarketRegionPort.findActiveRegionByCountry(countryCode);
        if (regionOpt.isEmpty()) {
            SalesChannelServiceError.PrimaryMarketRegionUnavailable error =
                    new SalesChannelServiceError.PrimaryMarketRegionUnavailable(countryCode);
            throw new SalesChannelServiceException(
                    error,
                    "Primary market country does not belong to an active region"
            );
        }
        Id regionId = regionOpt.get();
        channel.enableRegion(regionId, true);
        SalesChannel savedChannel = salesChannels.save(channel);
        Id savedId = savedChannel.getId();
        return new ProvisionSalesChannelResult(savedId, true);
    }
}
