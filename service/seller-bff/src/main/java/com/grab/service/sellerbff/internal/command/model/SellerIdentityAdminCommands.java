package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessAssignmentOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.CreateRoleRecord;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.GrantAccessRecord;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;

import java.util.Set;

public final class SellerIdentityAdminCommands {

    private SellerIdentityAdminCommands() {}

    public record CreateRoleCommand(
            CreateRoleRecord request
    ) implements Command<RoleOutboundResult> {}

    public record GrantAuthorityCommand(
            String roleCode,
            String authorityCode
    ) implements Command<Void> {}

    public record RevokeAuthorityCommand(
            String roleCode,
            String authorityCode
    ) implements Command<Void> {}

    public record GrantAccessCommand(
            GrantAccessRecord request,
            String actorUserId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoles
    ) implements Command<AccessAssignmentOutboundResult> {}

    public record ChangeAssignmentStatusCommand(
            String assignmentId,
            String status,
            String actorUserId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoles
    ) implements Command<AccessAssignmentOutboundResult> {}

    public record SwitchAccessContextCommand(
            String userId,
            String targetAssignmentId,
            String currentRefreshToken
    ) implements Command<SellerAuthOutboundResult> {}
}
