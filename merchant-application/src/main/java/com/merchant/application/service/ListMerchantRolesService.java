package com.merchant.application.service;

import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.port.inbound.ListMerchantRolesUseCase;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.ListMerchantRolesRequest;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRoleEntry;
import com.merchant.application.port.outbound.IdentityRoleManagementPort.MerchantRolePage;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.application.security.MerchantScopeManifest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class ListMerchantRolesService implements ListMerchantRolesUseCase {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final Set<String> ALLOWED_SYSTEM_ROLES = Set.of(MerchantAdminAccessProfile.ADMIN_ROLE_CODE);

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
        Pageable pageable = query.pageable() == null || query.pageable().isUnpaged()
                ? PageRequest.of(0, DEFAULT_PAGE_SIZE)
                : query.pageable();
        ListMerchantRolesRequest request = new ListMerchantRolesRequest(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId,
                query.name(),
                query.code(),
                query.kind(),
                query.active(),
                query.assignable(),
                query.authorityCode(),
                ALLOWED_SYSTEM_ROLES,
                pageable.getPageNumber(),
                pageable.getPageSize()
        );
        MerchantRolePage rolePage = roleManagement.listRoles(request);
        if (rolePage == null || rolePage.content().isEmpty()) {
            long total = rolePage == null ? 0L : rolePage.totalElements();
            return new PageImpl<>(List.of(), pageable, total);
        }
        List<MerchantRoleResult> content = rolePage.content().stream()
                .map(ListMerchantRolesService::toResult)
                .toList();
        return new PageImpl<>(content, pageable, rolePage.totalElements());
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
