package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;
import com.merchant.application.policy.MerchantRoleDelegationPolicy;
import com.merchant.application.port.inbound.UpdateMerchantRoleUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRoleEntry;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.UpdateMerchantRoleRequest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class UpdateMerchantRoleService implements UpdateMerchantRoleUseCase {

    private final MerchantAccountRepository merchants;
    private final MerchantRoleDelegationPolicy delegationPolicy;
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
        if (!merchant.isOperational()) {
            String statusName = merchant.getStatus().name();
            MerchantDomainError error = new MerchantDomainError.MerchantNotOperational(merchantIdValue, statusName);
            throw new MerchantDomainException(error, "Cannot manage roles for non-operational merchant");
        }
        merchant.requireSupportsTeamManagement();

        MerchantAccessScope scope = MerchantAccessScope.require(command.scopeKey(), command.scopeId());
        Set<String> allowedAuthorities = delegationPolicy.requireDelegableAuthorities(
                command.authorityCodes(),
                command.actorAuthorities()
        );
        UpdateMerchantRoleRequest request = new UpdateMerchantRoleRequest(
                scope.scopeKey(),
                scope.scopeId(),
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
