package com.identity.domain.service;

import com.grab.framework.id.impl.CommonId;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.Role;
import com.identity.domain.enums.AccessAssignmentStatus;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.service.AccessReplacementDomainService.AccessReplacementOutcome;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.aggregate.Authority;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessReplacementDomainServiceTest {

    private final AccessReplacementDomainService service = new AccessReplacementDomainService();
    private final Instant now = Instant.parse("2026-12-19T10:00:00Z");
    private final CommonId userId = new CommonId("usr-1");
    private final AccessScope scope = AccessScope.from("merchant.account", "mer-1");

    @Test
    void planReplacement_retiresPreviousAndCreatesNewAssignment() {
        AccessAssignment current = new AccessAssignment(
                new CommonId("a-1"), userId, "OPERATOR", scope,
                AccessAssignmentStatus.ACTIVE, new CommonId("admin"), now.minusSeconds(60), now.minusSeconds(60), null
        );
        Authority read = Authority.rehydrate(new CommonId("auth-1"), "CATALOG_READ", "catalog", "Read", null, true);
        Role target = Role.createCustom(new CommonId("r-2"), "SUPERVISOR", "Supervisor", null, scope, Set.of(read));

        AccessReplacementOutcome outcome = service.planReplacement(
                List.of(current), userId, scope, "OPERATOR", Optional.of(target), new CommonId("a-2"), now
        );

        assertThat(outcome.retiredAssignments()).containsExactly(current);
        assertThat(current.getStatus()).isEqualTo(AccessAssignmentStatus.REVOKED);
        assertThat(outcome.createdNewAssignment()).isTrue();
        assertThat(outcome.activeAssignment().getRoleCode()).isEqualTo("SUPERVISOR");
    }

    @Test
    void planReplacement_rejectsRoleFromDifferentScope() {
        Authority read = Authority.rehydrate(new CommonId("auth-1"), "CATALOG_READ", "catalog", "Read", null, true);
        Role otherScope = Role.createCustom(
                new CommonId("r-2"), "SUPERVISOR", "Supervisor", null,
                AccessScope.from("merchant.account", "mer-other"), Set.of(read)
        );

        assertThatThrownBy(() -> service.planReplacement(
                List.of(), userId, scope, null, Optional.of(otherScope), new CommonId("a-2"), now
        ))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.RoleScopeMismatch.class));
    }
}
