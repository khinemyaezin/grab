package com.merchant.application.service;

import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.port.inbound.GetC2CApplicationUseCase;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.model.read.GetC2CApplicationQuery;
import com.merchant.application.model.read.GetC2CApplicationResult;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.domain.enums.MerchantType;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetC2CApplicationService implements GetC2CApplicationUseCase {

    private final MerchantAccountQueryPort merchantAccountQueryPort;

    public GetC2CApplicationResult execute(GetC2CApplicationQuery query) {
        return merchantAccountQueryPort.findByApplicantUserIdAndType(
                        query.applicantUserId().getValue(),
                        MerchantType.C2C_SELLER
                )
                .map(this::getC2CApplicationResult)
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.MerchantNotFound("C2C profile for " + query.applicantUserId()),
                        "C2C Merchant profile not found"
                ));
    }

    private GetC2CApplicationResult getC2CApplicationResult(MerchantAccountView merchantAccount) {
        boolean completedBasicInfo = isPresent(merchantAccount.displayName())
                && isPresent(merchantAccount.primaryMarketCountryCode());
        boolean completedContactInfo = isPresent(merchantAccount.legalName())
                && isPresent(merchantAccount.contactEmail())
                && isPresent(merchantAccount.contactPhone());
        boolean completedAddressInfo = isPresent(merchantAccount.addressLine1())
                && isPresent(merchantAccount.addressCity())
                && isPresent(merchantAccount.addressPostalCode())
                && isPresent(merchantAccount.addressCountryCode());
        return new GetC2CApplicationResult(
                merchantAccount.merchantId(),
                merchantAccount.applicantUserId(),
                merchantAccount.type().name(),
                merchantAccount.status().name(),
                merchantAccount.primaryMarketCountryCode(),
                merchantAccount.legalName(),
                merchantAccount.displayName(),
                merchantAccount.contactEmail(),
                merchantAccount.contactPhone(),
                merchantAccount.addressLine1(),
                merchantAccount.addressLine2(),
                merchantAccount.addressCity(),
                merchantAccount.addressRegion(),
                merchantAccount.addressPostalCode(),
                merchantAccount.addressCountryCode(),
                merchantAccount.lifecycleReason(),
                completedContactInfo,
                completedBasicInfo,
                completedAddressInfo
        );
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
