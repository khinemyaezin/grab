package com.merchant.application.service;

import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.read.AssignableMerchantAuthorityResult;
import com.merchant.application.model.read.ListAssignableMerchantAuthoritiesQuery;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.port.inbound.ListAssignableMerchantAuthoritiesUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.AssignableAuthorityEntry;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.domain.service.MerchantAuthorityDelegationService;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class ListAssignableMerchantAuthoritiesService implements ListAssignableMerchantAuthoritiesUseCase {

    private final MerchantAccountQueryPort merchantAccounts;
    private final MerchantAuthorityDelegationService delegationService;
    private final IdentityRoleManagementPort roleManagement;

    @Override
    public List<AssignableMerchantAuthorityResult> execute(ListAssignableMerchantAuthoritiesQuery query) {
        String merchantId = query.merchantId().getValue();
        Optional<MerchantAccountView> existing = merchantAccounts.findById(merchantId);
        if (existing.isEmpty()) {
            MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantId);
            throw new MerchantServiceException(error, "Merchant not found");
        }
        Set<String> allowed = delegationService.resolveAssignableAuthorities(
                MerchantAdminAccessProfile.declaredAuthorityCodes(),
                query.actorAuthorities()
        );
        if (allowed.isEmpty()) {
            return List.of();
        }
        List<AssignableAuthorityEntry> entries = roleManagement.listAssignableAuthorities(allowed);
        return entries.stream()
                .map(ListAssignableMerchantAuthoritiesService::toResult)
                .toList();
    }

    private static AssignableMerchantAuthorityResult toResult(AssignableAuthorityEntry entry) {
        return new AssignableMerchantAuthorityResult(
                entry.code(),
                entry.moduleKey(),
                entry.name(),
                entry.description()
        );
    }
}
