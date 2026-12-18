package com.identity.application.service;

import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.ListAuthoritiesByCodesQuery;
import com.identity.application.port.inbound.ListAuthoritiesByCodesUseCase;
import com.identity.application.port.outbound.RoleQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
public class ListAuthoritiesByCodesService implements ListAuthoritiesByCodesUseCase {

    private final RoleQueryPort roleQueryPort;

    @Override
    public List<AssignableAuthorityView> execute(ListAuthoritiesByCodesQuery query) {
        if (query == null || query.authorityCodes() == null) {
            return roleQueryPort.findAllActiveAuthorities();
        }
        Set<String> codes = query.authorityCodes();
        if (codes.isEmpty()) {
            return List.of();
        }
        return roleQueryPort.findActiveAuthoritiesByCodes(codes);
    }
}
