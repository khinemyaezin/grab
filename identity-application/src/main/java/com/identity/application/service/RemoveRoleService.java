package com.identity.application.service;

import com.grab.framework.id.Id;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.RemoveRoleCommand;
import com.identity.application.port.inbound.RemoveRoleUseCase;
import com.identity.domain.aggregate.Role;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Optional;

@RequiredArgsConstructor
public class RemoveRoleService implements RemoveRoleUseCase {

    private final RoleRepository roleRepository;
    private final AccessAssignmentRepository accessAssignmentRepository;
    private final AccessInvitationRepository accessInvitationRepository;

    @Override
    public void execute(RemoveRoleCommand command) {
        String roleCode = command.roleCode().trim().toUpperCase(Locale.ROOT);
        Optional<Role> existing = roleRepository.findByCodeAndScope(roleCode, command.scope());
        if (existing.isEmpty()) {
            if (command.scope() != null
                    && roleRepository.findByCode(roleCode)
                    .filter(r -> r.getKind() == RoleKind.SYSTEM)
                    .isPresent()) {
                IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(roleCode);
                throw new IdentityDomainValidationException(
                        error,
                        "System roles can only be changed through a release migration"
                );
            }
            IdentityServiceError error = new IdentityServiceError.RoleNotFound(roleCode);
            throw new IdentityServiceException(error, "Role not found");
        }

        Role role = existing.get();
        role.requireOwnedBy(command.scope());
        role.requireRemovable();

        Id roleId = role.getId();
        boolean hasActiveAssignment = accessAssignmentRepository.existsActiveByRoleId(roleId);
        boolean hasPendingInvitation = accessInvitationRepository.existsPendingByRoleId(roleId);
        if (hasActiveAssignment || hasPendingInvitation) {
            IdentityDomainError error = new IdentityDomainError.RoleInUse(role.getCode());
            throw new IdentityDomainValidationException(
                    error,
                    "Role is currently referenced by active assignments or pending invitations"
            );
        }

        accessAssignmentRepository.detachInactiveByRoleId(roleId);
        accessInvitationRepository.detachNonPendingByRoleId(roleId);
        roleRepository.delete(role);
    }
}
