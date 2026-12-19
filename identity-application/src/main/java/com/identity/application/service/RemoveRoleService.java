package com.identity.application.service;

import com.grab.framework.id.Id;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.RemoveRoleCommand;
import com.identity.application.port.inbound.RemoveRoleUseCase;
import com.identity.domain.aggregate.Role;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.service.RoleCatalogDomainService;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class RemoveRoleService implements RemoveRoleUseCase {

    private final RoleRepository roleRepository;
    private final AccessAssignmentRepository accessAssignmentRepository;
    private final AccessInvitationRepository accessInvitationRepository;
    private final RoleCatalogDomainService roleCatalogService;

    @Override
    public void execute(RemoveRoleCommand command) {
        String roleCode = roleCatalogService.normalizeRoleCode(command.roleCode());
        Optional<Role> existing = roleRepository.findByCodeAndScope(roleCode, command.scope());
        if (existing.isEmpty()) {
            Optional<Role> existingGlobal = command.scope() == null
                    ? Optional.empty()
                    : roleRepository.findByCode(roleCode);
            if (roleCatalogService.isSystemRoleConflict(roleCode, command.scope(), existingGlobal)) {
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
        Id roleId = role.getId();
        boolean hasActiveAssignment = accessAssignmentRepository.existsActiveByRoleId(roleId);
        boolean hasPendingInvitation = accessInvitationRepository.existsPendingByRoleId(roleId);
        role.requireRemovable(hasActiveAssignment, hasPendingInvitation);

        accessAssignmentRepository.detachInactiveByRoleId(roleId);
        accessInvitationRepository.detachNonPendingByRoleId(roleId);
        roleRepository.delete(role);
    }
}
