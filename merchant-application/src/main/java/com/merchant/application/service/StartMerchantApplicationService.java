package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.StartMerchantApplicationCommand;
import com.merchant.application.port.inbound.StartMerchantApplicationUseCase;
import com.merchant.application.port.outbound.PrimaryMarketRegionPort;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantRegistrationPolicy;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Locale;

@RequiredArgsConstructor
public class StartMerchantApplicationService implements StartMerchantApplicationUseCase {

    private final MerchantAccountRepository merchants;
    private final MerchantRegistrationPolicy registrationPolicy;
    private final IdGenerator ids;
    private final PrimaryMarketRegionPort primaryMarketRegionPort;

    @Override
    public MerchantAccountResult execute(StartMerchantApplicationCommand command) {
        Id applicantId = command.applicantUserId();
        MerchantType type = command.type();
        String normalizedCountryCode = normalizeCountryCode(command.primaryMarketCountryCode());
        Id merchantId = ids.generateId();
        Instant now = Instant.now();
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId,
                applicantId,
                type,
                normalizedCountryCode,
                command.displayName(),
                now
        );

        boolean hasOpenApplication = merchants.existsOpenApplication(applicantId, type);
        registrationPolicy.requireNoOpenApplication(applicantId, type, hasOpenApplication);

        boolean hasActiveRegion = primaryMarketRegionPort.hasActiveRegion(normalizedCountryCode);
        if (!hasActiveRegion) {
            MerchantServiceError error = new MerchantServiceError.PrimaryMarketRegionUnavailable(normalizedCountryCode);
            throw new MerchantServiceException(error, "Primary market country does not belong to an active region");
        }

        MerchantAccount saved = merchants.save(merchant);
        return MerchantAccountResult.from(saved);
    }

    private static String normalizeCountryCode(String countryCode) {
        if (countryCode == null) {
            return null;
        }
        String trimmed = countryCode.trim();
        return trimmed.toUpperCase(Locale.ROOT);
    }
}
