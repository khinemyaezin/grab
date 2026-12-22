package com.catalog.application.service;

import com.catalog.application.model.write.UpsertMerchantAvailabilityCommand;
import com.catalog.application.port.inbound.UpsertMerchantAvailabilityUseCase;
import com.catalog.domain.port.outbound.MerchantAvailabilityRepository;

import java.time.Instant;

public class UpsertMerchantAvailabilityService implements UpsertMerchantAvailabilityUseCase {

    private final MerchantAvailabilityRepository merchantAvailabilityRepository;

    public UpsertMerchantAvailabilityService(MerchantAvailabilityRepository merchantAvailabilityRepository) {
        this.merchantAvailabilityRepository = merchantAvailabilityRepository;
    }

    @Override
    public Void execute(UpsertMerchantAvailabilityCommand command) {
        String merchantId = command.merchantId();
        String status = command.status();
        String merchantType = command.merchantType();
        Instant occurredAt = command.occurredAt();
        if (occurredAt != null) {
            merchantAvailabilityRepository.upsert(merchantId, status, merchantType, occurredAt);
            return null;
        }
        merchantAvailabilityRepository.upsert(merchantId, status, merchantType);
        return null;
    }
}
