package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;
import com.merchant.application.port.inbound.UpdateMerchantRoleUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRoleEntry;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.UpdateMerchantRoleRequest;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantAuthorityDelegationService;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class UpdateMerchantRoleService implements UpdateMerchantRoleUseCase {

    private final MerchantAccountRepository merchants;
    private final MerchantAuthorityDelegationService delegationService;
    private final IdentityRoleManagementPort roleManagement;

    @Override
    public MerchantRoleResult execute(UpdateMerchantRoleCommand command) {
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
        UpdateMerchantRoleRequest request = new UpdateMerchantRoleRequest(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantIdValue,
                command.roleCode(),
                command.name(),
                command.description(),
                command.active(),
                allowedAuthorities
        );
        MerchantRoleEntry updated = roleManagement.updateRole(request);
        return toResult(updated);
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
