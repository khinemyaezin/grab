package com.grab.service.sellerbff.internal.query.handler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UserProfileDetailResponse;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetCurrentUserProfileQueryHandlerTest {

    @Test
    void delegatesToOutboundPortFindCurrentUser() {
        SellerIdentityAdminOutboundPort outboundPort = mock(SellerIdentityAdminOutboundPort.class);
        UserProfileDetailResponse expected = new UserProfileDetailResponse(
                "plat-1",
                "seller@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        when(outboundPort.findCurrentUser()).thenReturn(Optional.of(expected));
        GetCurrentUserProfileQueryHandler handler = new GetCurrentUserProfileQueryHandler(outboundPort);
        GetCurrentUserProfileQuery query = new GetCurrentUserProfileQuery();

        Optional<UserProfileDetailResponse> result = handler.handle(query);

        assertThat(result).contains(expected);
        assertThat(handler.getQueryType()).isEqualTo(GetCurrentUserProfileQuery.class);
        verify(outboundPort).findCurrentUser();
    }
}
