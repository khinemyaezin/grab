package com.grab.service.sellerbff.internal.query.handler;

import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.CurrentUserProfileResult;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetCurrentUserProfileQueryHandlerTest {

    @Test
    void delegatesToOutboundPortsForMerchantContextProfile() {
        SellerIdentityAdminOutboundPort identityPort = mock(SellerIdentityAdminOutboundPort.class);
        SellerMerchantOutboundPort merchantPort = mock(SellerMerchantOutboundPort.class);
        UserProfileDetailOutboundResult detail = new UserProfileDetailOutboundResult(
                "plat-1",
                "seller@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        MerchantOutboundResult merchant = new MerchantOutboundResult(
                "mer-1",
                "THIRD_PARTY",
                "ACTIVE",
                "Urban Wear Co",
                "Urban Wear",
                now,
                now
        );
        when(identityPort.findCurrentUser()).thenReturn(Optional.of(detail));
        when(merchantPort.findMerchantById("mer-1", "plat-1")).thenReturn(Optional.of(merchant));

        GetCurrentUserProfileQueryHandler handler = new GetCurrentUserProfileQueryHandler(identityPort, merchantPort);
        GetCurrentUserProfileQuery query = new GetCurrentUserProfileQuery("merchant.account", "mer-1", "plat-1");

        Optional<CurrentUserProfileResult> result = handler.handle(query);

        assertThat(result).contains(new CurrentUserProfileResult(detail, "THIRD_PARTY"));
        assertThat(handler.getQueryType()).isEqualTo(GetCurrentUserProfileQuery.class);
        verify(identityPort).findCurrentUser();
        verify(merchantPort).findMerchantById("mer-1", "plat-1");
    }

    @Test
    void skipsMerchantLookupForNonMerchantContext() {
        SellerIdentityAdminOutboundPort identityPort = mock(SellerIdentityAdminOutboundPort.class);
        SellerMerchantOutboundPort merchantPort = mock(SellerMerchantOutboundPort.class);
        UserProfileDetailOutboundResult detail = new UserProfileDetailOutboundResult(
                "plat-2",
                "warehouse@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        when(identityPort.findCurrentUser()).thenReturn(Optional.of(detail));

        GetCurrentUserProfileQueryHandler handler = new GetCurrentUserProfileQueryHandler(identityPort, merchantPort);
        Optional<CurrentUserProfileResult> result = handler.handle(
                new GetCurrentUserProfileQuery("inventory.fulfillment-location", "loc-1", "plat-2")
        );

        assertThat(result).contains(new CurrentUserProfileResult(detail, null));
        verifyNoInteractions(merchantPort);
    }
}
