package com.identity.domain.port.outbound;

import com.grab.framework.id.Id;
import com.identity.domain.aggregate.Role;
import com.identity.domain.valueobject.AccessScope;

import java.util.Optional;
import java.util.Set;

public interface RoleRepository {
    Optional<Role> findByUuid(Id id);

    Optional<Role> findByCode(String code);

    Optional<Role> findByCodeAndScope(String code, AccessScope scope);

    Set<Role> findByCodes(Set<String> codes);

    Role save(Role role);

    void delete(Role role);
}
