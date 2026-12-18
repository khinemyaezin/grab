package com.merchant.application.service;

import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.policy.MerchantRoleVisibilityPolicy;
import com.merchant.application.port.inbound.ListMerchantRolesUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.ListMerchantRolesRequest;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRoleEntry;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class ListMerchantRolesService implements ListMerchantRolesUseCase {

    private final MerchantAccountQueryPort merchantAccounts;
    private final IdentityRoleManagementPort roleManagement;

    @Override
    public Page<MerchantRoleResult> execute(ListMerchantRolesQuery query) {
        String merchantId = query.merchantId().getValue();
        Optional<MerchantAccountView> existing = merchantAccounts.findById(merchantId);
        if (existing.isEmpty()) {
            MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantId);
            throw new MerchantServiceException(error, "Merchant not found");
        }
        MerchantAccessScope scope = MerchantAccessScope.require(query.scopeKey(), query.scopeId());
        Pageable pageable = query.pageable();
        ListMerchantRolesRequest request = new ListMerchantRolesRequest(
                scope.scopeKey(),
                scope.scopeId(),
                query.name(),
                query.code(),
                query.kind(),
                query.active(),
                query.assignable(),
                query.authorityCode()
        );
        List<MerchantRoleEntry> generalRoles = roleManagement.listRoles(request);
        List<MerchantRoleResult> filtered = (generalRoles == null ? List.<MerchantRoleEntry>of() : generalRoles)
                .stream()
                .filter(entry -> MerchantRoleVisibilityPolicy.isVisibleInScope(
                        entry.code(),
                        entry.kind(),
                        entry.scopeKey(),
                        entry.scopeId(),
                        scope.scopeKey(),
                        scope.scopeId()
                ))
                .map(ListMerchantRolesService::toResult)
                .toList();

        if (pageable == null || pageable.isUnpaged()) {
            return new PageImpl<>(filtered);
        }
        int total = filtered.size();
        int fromIndex = (int) Math.min(pageable.getOffset(), total);
        int toIndex = Math.min(fromIndex + pageable.getPageSize(), total);
        List<MerchantRoleResult> pageContent = filtered.subList(fromIndex, toIndex);
        return new PageImpl<>(pageContent, pageable, total);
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
