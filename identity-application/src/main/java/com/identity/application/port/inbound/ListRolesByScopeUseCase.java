package com.identity.application.port.inbound;

import com.identity.application.model.read.ListRolesByScopeQuery;
import com.identity.application.model.read.ListRolesResult;

import java.util.List;

public interface ListRolesByScopeUseCase {
    List<ListRolesResult> execute(ListRolesByScopeQuery query);
}
