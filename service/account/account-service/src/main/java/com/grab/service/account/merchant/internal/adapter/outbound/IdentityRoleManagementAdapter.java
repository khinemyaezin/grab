package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.ListAuthoritiesByCodesQuery;
import com.identity.application.model.read.ListRolesQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.application.model.write.CreateRoleCommand;
import com.identity.application.model.write.RemoveRoleCommand;
import com.identity.application.model.write.RoleResult;
import com.identity.application.model.write.UpdateRoleCommand;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.valueobject.AccessScope;
import com.merchant.application.port.outbound.IdentityRoleManagementPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class IdentityRoleManagementAdapter implements IdentityRoleManagementPort {

    private final CommandBus commandBus;
    private final QueryBus queryBus;

    public IdentityRoleManagementAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus
    ) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public MerchantRolePage listRoles(ListMerchantRolesRequest request) {
        RoleKind kind = parseKind(request.kind());
        AccessScope scope = AccessScope.from(request.scopeKey(), request.scopeId());
        RoleSearchCriteria criteria = new RoleSearchCriteria(
                request.query(),
                request.code(),
                kind,
                request.active(),
                request.assignable(),
                request.authorityCode(),
                scope,
                true,
                request.allowedUnscopedSystemRoleCodes()
        );
        int safePage = Math.max(request.page(), 0);
        int safeSize = Math.max(request.size(), 1);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        ListRolesQuery query = new ListRolesQuery(criteria, pageable);
        Page<ListRolesResult> page = queryBus.dispatch(query);
        if (page == null || page.isEmpty()) {
            long total = page == null ? 0L : page.getTotalElements();
            return new MerchantRolePage(List.of(), total);
        }
        List<MerchantRoleEntry> content = page.getContent().stream()
                .map(IdentityRoleManagementAdapter::toEntry)
                .toList();
        return new MerchantRolePage(content, page.getTotalElements());
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public MerchantRoleEntry createRole(CreateMerchantRoleRequest request) {
        AccessScope scope = AccessScope.from(request.scopeKey(), request.scopeId());
        CreateRoleCommand command = new CreateRoleCommand(
                request.roleCode(),
                request.name(),
                request.description(),
                scope,
                request.authorityCodes()
        );
        RoleResult created = commandBus.dispatch(command);
        return toEntry(created);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public MerchantRoleEntry updateRole(UpdateMerchantRoleRequest request) {
        AccessScope scope = AccessScope.from(request.scopeKey(), request.scopeId());
        UpdateRoleCommand command = new UpdateRoleCommand(
                request.roleCode(),
                scope,
                request.name(),
                request.description(),
                request.active(),
                request.authorityCodes()
        );
        RoleResult updated = commandBus.dispatch(command);
        return toEntry(updated);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public void removeRole(RemoveMerchantRoleRequest request) {
        AccessScope scope = AccessScope.from(request.scopeKey(), request.scopeId());
        RemoveRoleCommand command = new RemoveRoleCommand(request.roleCode(), scope);
        commandBus.dispatch(command);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public List<AssignableAuthorityEntry> listAssignableAuthorities(Set<String> allowedAuthorityCodes) {
        if (allowedAuthorityCodes == null || allowedAuthorityCodes.isEmpty()) {
            return List.of();
        }
        ListAuthoritiesByCodesQuery query = new ListAuthoritiesByCodesQuery(allowedAuthorityCodes);
        List<AssignableAuthorityView> views = queryBus.dispatch(query);
        if (views == null) {
            return List.of();
        }
        return views.stream()
                .map(IdentityRoleManagementAdapter::toAuthorityEntry)
                .toList();
    }

    private static RoleKind parseKind(String kind) {
        if (kind == null || kind.isBlank()) {
            return null;
        }
        String normalized = kind.trim().toUpperCase(Locale.ROOT);
        return RoleKind.valueOf(normalized);
    }

    private static MerchantRoleEntry toEntry(RoleResult result) {
        return new MerchantRoleEntry(
                result.code(),
                result.name(),
                result.description(),
                result.kind(),
                result.active(),
                result.assignable(),
                result.authorities(),
                result.scopeKey(),
                result.scopeId()
        );
    }

    private static MerchantRoleEntry toEntry(ListRolesResult result) {
        return new MerchantRoleEntry(
                result.code(),
                result.name(),
                result.description(),
                result.kind(),
                result.active(),
                result.assignable(),
                result.authorities(),
                result.scopeKey(),
                result.scopeId()
        );
    }

    private static AssignableAuthorityEntry toAuthorityEntry(AssignableAuthorityView view) {
        return new AssignableAuthorityEntry(
                view.code(),
                view.moduleKey(),
                view.name(),
                view.description()
        );
    }
}
