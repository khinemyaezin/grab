package com.merchant.application.service;

import com.merchant.application.port.inbound.UpdateMerchantProfileUseCase;

import com.grab.framework.id.Id;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantRegistrationPolicy;
import com.merchant.domain.valueobject.*;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class UpdateMerchantProfileService implements UpdateMerchantProfileUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantRegistrationPolicy registrationPolicy;

    public MerchantAccountResult execute(UpdateMerchantProfileCommand command) {
        MerchantAccount merchant = find(command.merchantId());
        merchant.requireApplicant(command.applicantUserId());

        String existingDisplayName = merchant.getName().displayName();
        String resolvedDisplayName = isBlank(command.displayName())
                ? existingDisplayName
                : command.displayName();
        MerchantName name = new MerchantName(command.legalName(), resolvedDisplayName);
        ContactInformation contact = new ContactInformation(command.contactEmail(), command.contactPhone());

        BusinessRegistration registration = registration(command, merchant.getType().requiresBusinessRegistration());
        RegisteredAddress address = resolveRegisteredAddress(command, merchant.getType().requiresRegisteredAddress());

        Instant now = Instant.now();
        merchant.updateProfile(
                name,
                registration,
                contact,
                address,
                now
        );
        registrationPolicy.requireRegistrationAvailable(merchant);
        MerchantAccount saved = merchants.save(merchant);
        return MerchantAccountResult.from(saved);
    }

    private BusinessRegistration registration(UpdateMerchantProfileCommand command, boolean required) {
        if (isBlank(command.registrationCountryCode()) && isBlank(command.registrationNumber())) {
            if (required) {
                throw new MerchantDomainException(
                        new MerchantDomainError.InvalidField("businessRegistration"),
                        "Business registration is required for business merchants"
                );
            }
            return null;
        }
        return new BusinessRegistration(command.registrationCountryCode(), command.registrationNumber());
    }

    private RegisteredAddress resolveRegisteredAddress(UpdateMerchantProfileCommand command, boolean required) {
        boolean allBlank = isBlank(command.addressLine1())
                && isBlank(command.addressLine2())
                && isBlank(command.addressCity())
                && isBlank(command.addressRegion())
                && isBlank(command.addressPostalCode())
                && isBlank(command.addressCountryCode());
        if (allBlank && !required) {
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
        return merchants.findById(merchantId).orElseThrow(() -> notFound(merchantId));
    }

    private MerchantServiceException notFound(Id merchantId) {
        MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantId.getValue());
        return new MerchantServiceException(error, "Merchant account not found");
    }
}
