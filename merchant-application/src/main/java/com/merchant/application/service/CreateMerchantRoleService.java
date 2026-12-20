package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.port.inbound.CreateMerchantRoleUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.CreateMerchantRoleRequest;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRoleEntry;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantAuthorityDelegationService;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class CreateMerchantRoleService implements CreateMerchantRoleUseCase {

    private final MerchantAccountRepository merchants;
    private final MerchantAuthorityDelegationService delegationService;
    private final IdentityRoleManagementPort roleManagement;

    @Override
    public MerchantRoleResult execute(CreateMerchantRoleCommand command) {
        Id merchantId = command.merchantId();
        String merchantIdValue = merchantId.getValue();
        Optional<MerchantAccount> found = merchants.findById(merchantId);
        if (found.isEmpty()) {
            MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantIdValue);
            throw new MerchantServiceException(error, "Merchant not found");
        }
        MerchantAccount merchant = found.get();
        merchant.requireReadyForTeamManagement();

        Set<String> allowedAuthorities = delegationService.requireDelegableAuthorities(
                command.authorityCodes(),
                MerchantAdminAccessProfile.declaredAuthorityCodes(),
                command.actorAuthorities()
        );
        CreateMerchantRoleRequest request = new CreateMerchantRoleRequest(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantIdValue,
                command.roleCode(),
                command.name(),
                command.description(),
                allowedAuthorities
        );
        MerchantRoleEntry created = roleManagement.createRole(request);
        return toResult(created);
    }

    private static MerchantRoleResult toResult(MerchantRoleEntry entry) {
        return new MerchantRoleResult(
                entry.code(),
                entry.name(),
                entry.description(),
                entry.kind(),
                entry.active(),
                entry.assignable(),
                entry.authorities(),
                entry.scopeKey(),
                entry.scopeId()
        );
    }
}
