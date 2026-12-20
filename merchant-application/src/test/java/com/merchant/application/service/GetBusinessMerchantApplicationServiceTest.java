package com.merchant.application.service;

import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetBusinessMerchantApplicationServiceTest {

    @Test
    void execute_returnsAccurateCompletionFlagsAndSavedDetails() {
        MerchantAccountQueryPort queryPort = mock(MerchantAccountQueryPort.class);
        Instant now = Instant.now();
        MerchantAccountView draftAfterStep1 = new MerchantAccountView(
                "mer-1", "user-1", MerchantType.THIRD_PARTY, "SG",
                null, "Urban Wear",
                null, null,
                null, null,
                null, null, null, null, null, null,
                MerchantStatus.DRAFT, null, null, null, now, now, 0L
        );
        when(queryPort.findByApplicantUserIdAndType("user-1", MerchantType.THIRD_PARTY))
                .thenReturn(Optional.of(draftAfterStep1));

        GetBusinessMerchantApplicationService service = new GetBusinessMerchantApplicationService(queryPort);
        GetBusinessMerchantApplicationResult result =
                service.execute(new GetBusinessMerchantApplicationQuery(new CommonId("user-1")));

        assertThat(result.completedBasicInfo()).isTrue();
        assertThat(result.completedContactInfo()).isFalse();
        assertThat(result.completedBusinessRegistration()).isFalse();
        assertThat(result.primaryMarketCountryCode()).isEqualTo("SG");
        assertThat(result.displayName()).isEqualTo("Urban Wear");
    }
}
