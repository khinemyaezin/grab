package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.read.ListPendingAccessInvitationsByScopeQuery;
import com.identity.application.model.write.AcceptAccessInvitationCommand;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CancelAccessInvitationCommand;
import com.identity.application.model.write.CreateAccessInvitationCommand;
import com.identity.application.model.write.DeclineAccessInvitationCommand;
import com.identity.application.model.write.ResendAccessInvitationCommand;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.time.Instant;
import java.util.List;

@Component
public class IdentityAccessInvitationAdapter implements IdentityAccessInvitationPort {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final IdGenerator idGenerator;

    public IdentityAccessInvitationAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            IdGenerator idGenerator
    ) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.idGenerator = idGenerator;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public InvitationEntry createInvitation(CreateInvitationRequest request) {
        Id invitedBy = idGenerator.convertIdFrom(request.invitedBy());
        CreateAccessInvitationCommand command = new CreateAccessInvitationCommand(
                request.inviteeEmail(),
                request.roleCode(),
                request.scopeKey(),
                request.scopeId(),
                request.expiresAt(),
                invitedBy,
                request.actorScopeKey(),
                request.actorScopeId(),
                request.actorRoleCodes()
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        return toEntry(result);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public AcceptedInvitationEntry acceptInvitation(AcceptInvitationRequest request) {
        Id invitationId = request.invitationId() == null || request.invitationId().isBlank()
                ? null
                : idGenerator.convertIdFrom(request.invitationId());
        Id userId = idGenerator.convertIdFrom(request.userId());
        AcceptAccessInvitationCommand command = new AcceptAccessInvitationCommand(
                invitationId,
                request.acceptanceToken(),
                request.expectedScopeKey(),
                request.expectedScopeId(),
                userId,
                request.userEmail()
        );
        AccessAssignmentResult result = commandBus.dispatch(command);
        return new AcceptedInvitationEntry(
                result.id(),
                result.userId(),
                result.roleCode(),
                result.scopeKey(),
                result.scopeId(),
                result.assignedBy()
        );
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public InvitationEntry cancelInvitation(CancelInvitationRequest request) {
        Id invitationId = idGenerator.convertIdFrom(request.invitationId());
        CancelAccessInvitationCommand command = new CancelAccessInvitationCommand(
                invitationId,
                request.actorScopeKey(),
                request.actorScopeId(),
                request.actorRoleCodes()
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        return toEntry(result);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public InvitationEntry resendInvitation(ResendInvitationRequest request) {
        Id invitationId = idGenerator.convertIdFrom(request.invitationId());
        ResendAccessInvitationCommand command = new ResendAccessInvitationCommand(
                invitationId,
                request.expiresAt(),
                request.actorScopeKey(),
                request.actorScopeId(),
                request.actorRoleCodes()
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        return toEntry(result);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public InvitationEntry declineInvitation(DeclineInvitationRequest request) {
        Id invitationId = idGenerator.convertIdFrom(request.invitationId());
        Id userId = idGenerator.convertIdFrom(request.userId());
        DeclineAccessInvitationCommand command = new DeclineAccessInvitationCommand(
                invitationId,
                userId,
                request.userEmail()
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        return toEntry(result);
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public List<InvitationEntry> listPendingByInviteeEmail(String inviteeEmail, String scopeKey) {
        ListPendingAccessInvitationsByEmailQuery query = new ListPendingAccessInvitationsByEmailQuery(
                inviteeEmail,
                scopeKey
        );
        List<AccessInvitationResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        return results.stream()
                .map(this::toEntry)
                .toList();
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public List<InvitationEntry> listPendingByScope(String scopeKey, String scopeId) {
        ListPendingAccessInvitationsByScopeQuery query = new ListPendingAccessInvitationsByScopeQuery(
                scopeKey,
                scopeId
        );
        List<AccessInvitationResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        return results.stream()
                .map(this::toEntry)
                .toList();
    }

    private InvitationEntry toEntry(AccessInvitationResult result) {
        Instant expiresAt = parseInstant(result.expiresAt());
        Instant createdAt = parseInstant(result.createdAt());
        return new InvitationEntry(
                result.id(),
                result.inviteeEmail(),
                result.roleCode(),
                result.scopeKey(),
                result.scopeId(),
                result.status(),
                result.invitedBy(),
                expiresAt,
                createdAt,
                result.acceptanceToken()
        );
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }
}
