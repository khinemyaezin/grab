package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.read.AssignableMerchantAuthorityResult;
import com.merchant.application.model.read.ListAssignableMerchantAuthoritiesQuery;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.RemoveMerchantRoleCommand;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;
import com.merchant.application.policy.MerchantRoleDelegationPolicy;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.AssignableAuthorityEntry;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.CreateMerchantRoleRequest;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.ListMerchantRolesRequest;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRoleEntry;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.RemoveMerchantRoleRequest;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.UpdateMerchantRoleRequest;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MerchantRoleServicesTest {

    private static final Id MERCHANT_ID = new CommonId("mer-1");

    private MerchantAccountRepository merchants;
    private MerchantAccountQueryPort merchantAccounts;
    private MerchantRoleDelegationPolicy delegationPolicy;
    private IdentityRoleManagementPort roleManagement;
    private ListMerchantRolesService listService;
    private ListAssignableMerchantAuthoritiesService assignableService;
    private CreateMerchantRoleService createService;
    private UpdateMerchantRoleService updateService;
    private RemoveMerchantRoleService removeService;

    @BeforeEach
    void setUp() {
        merchants = mock(MerchantAccountRepository.class);
        merchantAccounts = mock(MerchantAccountQueryPort.class);
        delegationPolicy = new MerchantRoleDelegationPolicy();
        roleManagement = mock(IdentityRoleManagementPort.class);

        listService = new ListMerchantRolesService(merchantAccounts, roleManagement);
        assignableService = new ListAssignableMerchantAuthoritiesService(
                merchantAccounts, delegationPolicy, roleManagement
        );
        createService = new CreateMerchantRoleService(merchants, delegationPolicy, roleManagement);
        updateService = new UpdateMerchantRoleService(merchants, delegationPolicy, roleManagement);
        removeService = new RemoveMerchantRoleService(merchants, roleManagement);

        Instant now = Instant.now();
        CommonId applicantId = new CommonId("owner-1");
        MerchantAccount merchant = MerchantAccount.startDraft(
                MERCHANT_ID, applicantId, MerchantType.THIRD_PARTY, "US", "Acme Store", now
        );
        MerchantName name = new MerchantName("Acme", "Acme Store");
        BusinessRegistration registration = new BusinessRegistration("US", "REG-1");
        ContactInformation contact = new ContactInformation("owner@acme.test", "+15550001");
        RegisteredAddress address = new RegisteredAddress("1 Main St", null, "NY", "NY", "10001", "US");
        merchant.updateProfile(name, registration, contact, address, now);
        merchant.submit(applicantId, now);
        CommonId reviewerId = new CommonId("reviewer-1");
        merchant.approve(reviewerId, now);
        when(merchants.findById(MERCHANT_ID)).thenReturn(Optional.of(merchant));

        MerchantAccountView view = new MerchantAccountView(
                "mer-1",
                "owner-1",
                MerchantType.THIRD_PARTY,
                "US",
                "Acme",
                "Acme Store",
                "US",
                "REG-1",
                "owner@acme.test",
                "+15550001",
                "1 Main St",
                null,
                "NY",
                "NY",
                "10001",
                "US",
                MerchantStatus.ACTIVE,
                null,
                null,
                null,
                now,
                now,
                1L
        );
        when(merchantAccounts.findById("mer-1")).thenReturn(Optional.of(view));
    }

    @Test
    void listRoles_validMerchant_filtersGeneralRolesAndPaginatesAccurately() {
        MerchantRoleEntry systemAdmin = new MerchantRoleEntry(
                "MERCHANT_ADMIN", "Merchant Admin", null, "SYSTEM", true, true, Set.of("ROLE_READ"), null, null
        );
        MerchantRoleEntry platformAdmin = new MerchantRoleEntry(
                "PLATFORM_ADMIN", "Platform Admin", null, "SYSTEM", true, true, Set.of("PLATFORM_ADMIN"), null, null
        );
        MerchantRoleEntry globalCustom = new MerchantRoleEntry(
                "GLOBAL_CUSTOM", "Global Custom", null, "CUSTOM", true, true, Set.of("CATALOG_READ"), null, null
        );
        MerchantRoleEntry scopedCashier = new MerchantRoleEntry(
                "CASHIER", "Cashier", null, "CUSTOM", true, true, Set.of("CATALOG_READ"), "merchant.storefront", "sf-1"
        );
        MerchantRoleEntry scopedManager = new MerchantRoleEntry(
                "STORE_MANAGER", "Store Manager", null, "CUSTOM", true, true, Set.of("CATALOG_READ"), "merchant.storefront", "sf-1"
        );
        MerchantRoleEntry otherScopeCustom = new MerchantRoleEntry(
                "OTHER_CASHIER", "Other Cashier", null, "CUSTOM", true, true, Set.of("CATALOG_READ"), "merchant.storefront", "sf-other"
        );
        when(roleManagement.listRoles(any())).thenReturn(List.of(
                systemAdmin, platformAdmin, globalCustom, scopedCashier, scopedManager, otherScopeCustom
        ));

        PageRequest pageable = PageRequest.of(0, 2);
        ListMerchantRolesQuery query = new ListMerchantRolesQuery(
                MERCHANT_ID, null, null, null, null, null, null, pageable, "merchant.storefront", "sf-1"
        );
        Page<MerchantRoleResult> result = listService.execute(query);

        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.getContent())
                .extracting(MerchantRoleResult::code)
                .containsExactly("MERCHANT_ADMIN", "CASHIER");

        ArgumentCaptor<ListMerchantRolesRequest> captor = ArgumentCaptor.forClass(ListMerchantRolesRequest.class);
        verify(roleManagement).listRoles(captor.capture());
        ListMerchantRolesRequest captured = captor.getValue();
        assertThat(captured.scopeKey()).isEqualTo("merchant.storefront");
        assertThat(captured.scopeId()).isEqualTo("sf-1");
    }

    @Test
    void listAssignableAuthorities_actorAuthorities_intersectsWithMerchantProfile() {
        AssignableAuthorityEntry entry = new AssignableAuthorityEntry(
                "CATALOG_READ", "catalog", "Catalog Read", "Read catalog"
        );
        when(roleManagement.listAssignableAuthorities(Set.of("CATALOG_READ"))).thenReturn(List.of(entry));

        ListAssignableMerchantAuthoritiesQuery query = new ListAssignableMerchantAuthoritiesQuery(
                MERCHANT_ID,
                Set.of("CATALOG_READ", "PLATFORM_ADMIN_WRITE")
        );
        List<AssignableMerchantAuthorityResult> results = assignableService.execute(query);

        assertThat(results).extracting(AssignableMerchantAuthorityResult::code).containsExactly("CATALOG_READ");
    }

    @Test
    void createAndUpdateRole_validAndOutOfBoundsAuthorities_enforcesCeilingAndForwardsScope() {
        MerchantRoleEntry createdEntry = new MerchantRoleEntry(
                "CATALOG_EDITOR", "Catalog Editor", "Desc", "CUSTOM", true, true,
                Set.of("CATALOG_READ"), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, "mer-1"
        );
        MerchantRoleEntry updatedEntry = new MerchantRoleEntry(
                "CATALOG_EDITOR", "Catalog Editor V2", "Desc2", "CUSTOM", false, true,
                Set.of("CATALOG_WRITE"), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, "mer-1"
        );
        when(roleManagement.createRole(any())).thenReturn(createdEntry);
        when(roleManagement.updateRole(any())).thenReturn(updatedEntry);

        CreateMerchantRoleCommand createCommand = new CreateMerchantRoleCommand(
                MERCHANT_ID, "CATALOG_EDITOR", "Catalog Editor", "Desc",
                Set.of("CATALOG_READ"), Set.of("CATALOG_READ", "CATALOG_WRITE"),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, "mer-1"
        );
        MerchantRoleResult created = createService.execute(createCommand);
        assertThat(created.scopeId()).isEqualTo("mer-1");
        ArgumentCaptor<CreateMerchantRoleRequest> createCaptor = ArgumentCaptor.forClass(CreateMerchantRoleRequest.class);
        verify(roleManagement).createRole(createCaptor.capture());
        assertThat(createCaptor.getValue().scopeKey()).isEqualTo(MerchantScopeManifest.ACCOUNT_SCOPE_KEY);
        assertThat(createCaptor.getValue().scopeId()).isEqualTo("mer-1");

        UpdateMerchantRoleCommand updateCommand = new UpdateMerchantRoleCommand(
                MERCHANT_ID, "CATALOG_EDITOR", "Catalog Editor V2", "Desc2", false,
                Set.of("CATALOG_WRITE"), Set.of("CATALOG_READ", "CATALOG_WRITE"),
                "merchant.storefront", "sf-1"
        );
        MerchantRoleResult updated = updateService.execute(updateCommand);
        assertThat(updated.active()).isFalse();
        ArgumentCaptor<UpdateMerchantRoleRequest> updateCaptor = ArgumentCaptor.forClass(UpdateMerchantRoleRequest.class);
        verify(roleManagement).updateRole(updateCaptor.capture());
        assertThat(updateCaptor.getValue().scopeKey()).isEqualTo("merchant.storefront");
        assertThat(updateCaptor.getValue().scopeId()).isEqualTo("sf-1");
        assertThat(updateCaptor.getValue().authorityCodes()).containsExactly("CATALOG_WRITE");

        CreateMerchantRoleCommand forbiddenCreate = new CreateMerchantRoleCommand(
                MERCHANT_ID, "SUPER_USER", "Super", null,
                Set.of("PLATFORM_ADMIN_WRITE"), Set.of("CATALOG_READ", "PLATFORM_ADMIN_WRITE"),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, "mer-1"
        );
        assertThatThrownBy(() -> createService.execute(forbiddenCreate))
                .isInstanceOf(MerchantServiceException.class)
                .satisfies(ex -> assertThat(((MerchantServiceException) ex).getMessageSource())
                        .isInstanceOf(MerchantServiceError.AuthorityDelegationForbidden.class));

        UpdateMerchantRoleCommand forbiddenUpdate = new UpdateMerchantRoleCommand(
                MERCHANT_ID, "CATALOG_EDITOR", "Catalog", null, true,
                Set.of("CATALOG_WRITE"), Set.of("CATALOG_READ"),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, "mer-1"
        );
        assertThatThrownBy(() -> updateService.execute(forbiddenUpdate))
                .isInstanceOf(MerchantServiceException.class)
                .satisfies(ex -> assertThat(((MerchantServiceException) ex).getMessageSource())
                        .isInstanceOf(MerchantServiceError.AuthorityDelegationForbidden.class));
    }

    @Test
    void removeRole_operationalMerchant_forwardsRequestScope() {
        RemoveMerchantRoleCommand command = new RemoveMerchantRoleCommand(
                MERCHANT_ID, "CATALOG_EDITOR", "merchant.storefront", "sf-1"
        );
        removeService.execute(command);

        ArgumentCaptor<RemoveMerchantRoleRequest> captor = ArgumentCaptor.forClass(RemoveMerchantRoleRequest.class);
        verify(roleManagement).removeRole(captor.capture());
        RemoveMerchantRoleRequest captured = captor.getValue();
        assertThat(captured.scopeKey()).isEqualTo("merchant.storefront");
        assertThat(captured.scopeId()).isEqualTo("sf-1");
        assertThat(captured.roleCode()).isEqualTo("CATALOG_EDITOR");
    }

    @Test
    void roleCrud_missingAccessScope_failsClosed() {
        ListMerchantRolesQuery missingListScope = new ListMerchantRolesQuery(
                MERCHANT_ID, null, null, null, null, null, null, PageRequest.of(0, 20), null, "mer-1"
        );
        assertThatThrownBy(() -> listService.execute(missingListScope))
                .isInstanceOf(MerchantDomainException.class);

        CreateMerchantRoleCommand missingCreateScope = new CreateMerchantRoleCommand(
                MERCHANT_ID, "CASHIER", "Cashier", null, Set.of("CATALOG_READ"), Set.of("CATALOG_READ"),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, null
        );
        assertThatThrownBy(() -> createService.execute(missingCreateScope))
                .isInstanceOf(MerchantDomainException.class);

        UpdateMerchantRoleCommand missingUpdateScope = new UpdateMerchantRoleCommand(
                MERCHANT_ID, "CASHIER", "Cashier", null, true, Set.of("CATALOG_READ"), Set.of("CATALOG_READ"),
                null, null
        );
        assertThatThrownBy(() -> updateService.execute(missingUpdateScope))
                .isInstanceOf(MerchantDomainException.class);

        RemoveMerchantRoleCommand missingRemoveScope = new RemoveMerchantRoleCommand(
                MERCHANT_ID, "CASHIER", "", "mer-1"
        );
        assertThatThrownBy(() -> removeService.execute(missingRemoveScope))
                .isInstanceOf(MerchantDomainException.class);
    }
}
