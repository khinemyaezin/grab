package com.merchant.application.service;

import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.port.inbound.GetBusinessMerchantApplicationUseCase;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.domain.enums.MerchantType;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetBusinessMerchantApplicationService implements GetBusinessMerchantApplicationUseCase {

    private final MerchantAccountQueryPort merchantAccountQueryPort;

    @Override
    public GetBusinessMerchantApplicationResult execute(GetBusinessMerchantApplicationQuery query) {
        return merchantAccountQueryPort.findByApplicantUserIdAndType(
                        query.applicantUserId().getValue(),
                        MerchantType.THIRD_PARTY
                )
                .map(this::toResult)
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.MerchantNotFound(
                                "Business merchant profile for " + query.applicantUserId()),
                        "Business merchant profile not found"
                ));
    }

    private GetBusinessMerchantApplicationResult toResult(MerchantAccountView merchant) {
        boolean completedBasicInfo = isPresent(merchant.displayName())
                && isPresent(merchant.primaryMarketCountryCode());
        boolean completedContactInfo = isPresent(merchant.legalName())
                && isPresent(merchant.contactEmail())
                && isPresent(merchant.contactPhone());
        boolean completedBusinessRegistration = isPresent(merchant.registrationCountryCode())
                && isPresent(merchant.registrationNumber());
        return new GetBusinessMerchantApplicationResult(
                merchant.merchantId(),
                merchant.applicantUserId(),
                merchant.type().name(),
                merchant.status().name(),
                merchant.primaryMarketCountryCode(),
                merchant.legalName(),
                merchant.displayName(),
                merchant.contactEmail(),
                merchant.contactPhone(),
                merchant.registrationCountryCode(),
                merchant.registrationNumber(),
                merchant.lifecycleReason(),
                completedContactInfo,
                completedBasicInfo,
                completedBusinessRegistration
        );
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
