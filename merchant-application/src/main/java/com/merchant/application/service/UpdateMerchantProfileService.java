package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
import com.merchant.application.port.inbound.UpdateMerchantProfileUseCase;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantRegistrationPolicy;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class UpdateMerchantProfileService implements UpdateMerchantProfileUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantRegistrationPolicy registrationPolicy;

    @Override
    public MerchantAccountResult execute(UpdateMerchantProfileCommand command) {
        Id merchantId = command.merchantId();
        MerchantAccount merchant = find(merchantId);
        Id applicantUserId = command.applicantUserId();
        merchant.requireApplicant(applicantUserId);

        MerchantName name = merchant.resolveProfileName(command.legalName(), command.displayName());
        ContactInformation contact = new ContactInformation(command.contactEmail(), command.contactPhone());
        BusinessRegistration registration = resolveRegistration(command);
        RegisteredAddress address = resolveRegisteredAddress(command);

        Instant now = Instant.now();
        merchant.updateProfile(name, registration, contact, address, now);

        boolean registrationTaken = isRegistrationTaken(registration, merchantId);
        registrationPolicy.requireRegistrationAvailable(registration, registrationTaken);

        MerchantAccount saved = merchants.save(merchant);
        return MerchantAccountResult.from(saved);
    }

    private boolean isRegistrationTaken(BusinessRegistration registration, Id merchantId) {
        if (registration == null) {
            return false;
        }
        return merchants.existsRegistration(registration, merchantId);
    }

    private BusinessRegistration resolveRegistration(UpdateMerchantProfileCommand command) {
        boolean countryBlank = isBlank(command.registrationCountryCode());
        boolean numberBlank = isBlank(command.registrationNumber());
        if (countryBlank && numberBlank) {
            return null;
        }
        return new BusinessRegistration(command.registrationCountryCode(), command.registrationNumber());
    }

    private RegisteredAddress resolveRegisteredAddress(UpdateMerchantProfileCommand command) {
        boolean allBlank = isBlank(command.addressLine1())
                && isBlank(command.addressLine2())
                && isBlank(command.addressCity())
                && isBlank(command.addressRegion())
                && isBlank(command.addressPostalCode())
                && isBlank(command.addressCountryCode());
        if (allBlank) {
            return null;
        }
        return new RegisteredAddress(
                command.addressLine1(),
                command.addressLine2(),
                command.addressCity(),
                command.addressRegion(),
                command.addressPostalCode(),
                command.addressCountryCode()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private MerchantAccount find(Id merchantId) {
        Optional<MerchantAccount> found = merchants.findById(merchantId);
        return found.orElseThrow(() -> notFound(merchantId));
    }

    private MerchantServiceException notFound(Id merchantId) {
        String merchantIdValue = merchantId.getValue();
        MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantIdValue);
        return new MerchantServiceException(error, "Merchant account not found");
    }
}
