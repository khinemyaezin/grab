package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.SubmitMerchantApplicationCommand;
import com.merchant.application.port.inbound.SubmitMerchantApplicationUseCase;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantRegistrationPolicy;
import com.merchant.domain.valueobject.BusinessRegistration;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class SubmitMerchantApplicationService implements SubmitMerchantApplicationUseCase {

    private final MerchantAccountRepository merchants;
    private final MerchantRegistrationPolicy registrationPolicy;

    @Override
    public MerchantAccountResult execute(SubmitMerchantApplicationCommand command) {
        Id merchantId = command.merchantId();
        Optional<MerchantAccount> found = merchants.findById(merchantId);
        MerchantAccount merchant = found.orElseThrow(() -> notFound(merchantId));
        Id applicantId = command.applicantUserId();
        merchant.requireApplicant(applicantId);

        Instant now = Instant.now();
        merchant.submit(applicantId, now);

        BusinessRegistration registration = merchant.getRegistration();
        boolean registrationTaken = isRegistrationTaken(registration, merchantId);
        registrationPolicy.requireRegistrationAvailable(registration, registrationTaken);

        MerchantAccount saved = merchants.save(merchant);
        Optional<MerchantAccount> refreshedOptional = merchants.findById(merchantId);
        MerchantAccount current = refreshedOptional.orElse(saved);
        return MerchantAccountResult.from(current);
    }

    private boolean isRegistrationTaken(BusinessRegistration registration, Id merchantId) {
        if (registration == null) {
            return false;
        }
        return merchants.existsRegistration(registration, merchantId);
    }

    private MerchantServiceException notFound(Id merchantId) {
        String merchantIdValue = merchantId.getValue();
        MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantIdValue);
        return new MerchantServiceException(error, "Merchant account not found");
    }
}
