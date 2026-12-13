package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UserProfileDetailResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SellerProfileQueryServiceTest {

    @Test
    void returnsEmptyWhenPrincipalIsNull() {
        QueryBus queryBus = mock(QueryBus.class);
        SellerProfileQueryService service = new SellerProfileQueryService(queryBus);

        Optional<CurrentUserProfileResponse> result = service.getProfile(null);

        assertThat(result).isEmpty();
        verifyNoInteractions(queryBus);
    }

    @Test
    void dispatchesGetCurrentUserProfileQueryForOnboardingPrincipalWithoutAccessContext() {
        QueryBus queryBus = mock(QueryBus.class);
        GetCurrentUserProfileQuery expectedQuery = new GetCurrentUserProfileQuery();
        UserProfileDetailResponse detail = new UserProfileDetailResponse(
                "plat-1",
                "onboarding@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        when(queryBus.dispatch(expectedQuery)).thenReturn(Optional.of(detail));

        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "onboarding@grab.test",
                Set.of(),
                Set.of(),
                null,
                1L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);
        SellerProfileQueryService service = new SellerProfileQueryService(queryBus);

        Optional<CurrentUserProfileResponse> result = service.getProfile(principal);

        assertThat(result).isPresent();
        CurrentUserProfileResponse profile = result.get();
        assertThat(profile.id()).isEqualTo("plat-1");
        assertThat(profile.email()).isEqualTo("onboarding@grab.test");
        assertThat(profile.currentAccessContext()).isNull();
        assertThat(profile.contextSelectionRequired()).isTrue();
        verify(queryBus).dispatch(expectedQuery);
    }

    @Test
    void dispatchesGetCurrentUserProfileQueryForNonMerchantScopedPrincipal() {
        QueryBus queryBus = mock(QueryBus.class);
        GetCurrentUserProfileQuery expectedQuery = new GetCurrentUserProfileQuery();
        UserProfileDetailResponse.AccessContextInfo assignment = new UserProfileDetailResponse.AccessContextInfo(
                "assign-7",
                "WAREHOUSE_STAFF",
                "inventory.fulfillment-location",
                "loc-1",
                "ACTIVE"
        );
        UserProfileDetailResponse detail = new UserProfileDetailResponse(
                "plat-2",
                "warehouse@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of(assignment)
        );
        when(queryBus.dispatch(expectedQuery)).thenReturn(Optional.of(detail));

        AccessContext accessContext = new AccessContext("assign-7", "inventory.fulfillment-location", "loc-1");
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-2",
                "http://localhost:9000",
                "sub-2",
                "warehouse@grab.test",
                Set.of("WAREHOUSE_STAFF"),
                Set.of("INVENTORY_READ"),
                accessContext,
                1L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);
        SellerProfileQueryService service = new SellerProfileQueryService(queryBus);

        Optional<CurrentUserProfileResponse> result = service.getProfile(principal);

        assertThat(result).isPresent();
        CurrentUserProfileResponse profile = result.get();
        assertThat(profile.id()).isEqualTo("plat-2");
        assertThat(profile.contextSelectionRequired()).isFalse();
        CurrentUserProfileResponse.AccessContextInfo currentContext = profile.currentAccessContext();
        assertThat(currentContext).isNotNull();
        assertThat(currentContext.assignmentId()).isEqualTo("assign-7");
        assertThat(currentContext.scopeKey()).isEqualTo("inventory.fulfillment-location");
        assertThat(currentContext.scopeId()).isEqualTo("loc-1");
        assertThat(currentContext.roleCode()).isEqualTo("WAREHOUSE_STAFF");
        verify(queryBus).dispatch(expectedQuery);
    }
}
