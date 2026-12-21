package com.merchant.application.port.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public interface IdentityAccessInvitationPort {
    InvitationEntry createInvitation(CreateInvitationRequest request);

    AcceptedInvitationEntry acceptInvitation(AcceptInvitationRequest request);

    InvitationEntry cancelInvitation(CancelInvitationRequest request);

    default InvitationEntry resendInvitation(ResendInvitationRequest request) {
        throw new UnsupportedOperationException("Resend invitation is not supported");
    }

    default InvitationEntry declineInvitation(DeclineInvitationRequest request) {
        throw new UnsupportedOperationException("Decline invitation is not supported");
    }

    List<InvitationEntry> listPendingByInviteeEmail(String inviteeEmail, String scopeKey);

    List<InvitationEntry> listPendingByScope(String scopeKey, String scopeId);

    record CreateInvitationRequest(
            String inviteeEmail,
            String roleCode,
            String scopeKey,
            String scopeId,
            Instant expiresAt,
            String invitedBy,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoleCodes
    ) {
    }

    record AcceptInvitationRequest(
            String invitationId,
            String acceptanceToken,
            String expectedScopeKey,
            String expectedScopeId,
            String userId,
            String userEmail
    ) {
    }

    record CancelInvitationRequest(
            String invitationId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoleCodes
    ) {
    }

    record ResendInvitationRequest(
            String invitationId,
            Instant expiresAt,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoleCodes
    ) {
    }

    record DeclineInvitationRequest(
            String invitationId,
            String userId,
            String userEmail
    ) {
    }

    record InvitationEntry(
            String invitationId,
            String inviteeEmail,
            String roleCode,
            String scopeKey,
            String scopeId,
            String status,
            String invitedBy,
            Instant expiresAt,
            Instant createdAt,
            String acceptanceToken
    ) {
    }

    record AcceptedInvitationEntry(
            String assignmentId,
            String userId,
            String roleCode,
            String scopeKey,
            String scopeId,
            String invitedBy
    ) {
    }
}
