package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.RemoveMerchantRoleCommand;
import com.merchant.application.port.inbound.RemoveMerchantRoleUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.RemoveMerchantRoleRequest;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class RemoveMerchantRoleService implements RemoveMerchantRoleUseCase {

    private final MerchantAccountRepository merchants;
    private final IdentityRoleManagementPort roleManagement;

    @Override
    public void execute(RemoveMerchantRoleCommand command) {
        Id merchantId = command.merchantId();
        String merchantIdValue = merchantId.getValue();
        Optional<MerchantAccount> found = merchants.findById(merchantId);
        if (found.isEmpty()) {
            MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantIdValue);
            throw new MerchantServiceException(error, "Merchant not found");
        }
        MerchantAccount merchant = found.get();
        merchant.requireReadyForTeamManagement();

        RemoveMerchantRoleRequest request = new RemoveMerchantRoleRequest(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantIdValue,
                command.roleCode()
        );
        roleManagement.removeRole(request);
    }
}
